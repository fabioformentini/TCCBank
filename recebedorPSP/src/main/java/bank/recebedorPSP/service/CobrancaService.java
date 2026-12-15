package bank.recebedorPSP.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import bank.recebedorPSP.client.BancoCentralClient;
import bank.recebedorPSP.dto.CobrancaRequest;
import bank.recebedorPSP.dto.CobrancaResponse;
import bank.recebedorPSP.dto.TransacaoBCRequest;
import bank.recebedorPSP.model.ChavePix;
import bank.recebedorPSP.model.CobrancaPix;
import bank.recebedorPSP.model.MensagemTipo;
import bank.recebedorPSP.model.StatusPix;
import bank.recebedorPSP.model.StatusSPI;
import bank.recebedorPSP.repository.ChavePixRepository;
import bank.recebedorPSP.repository.CobrancaPixRepository;
import lombok.extern.slf4j.Slf4j;

/** Emissão e consulta de cobranças Pix ("Criar Cobrança Pix", Figura 3). */
@Slf4j
@Service
public class CobrancaService {

    private final CobrancaPixRepository cobrancaPixRepository;
    private final ChavePixRepository chavePixRepository;
    private final BancoCentralClient bancoCentralClient;
    private final MensagemService mensagemService;
    private final AuditoriaService auditoriaService;
    private final ExpiracaoService expiracaoService;
    private final String publicBaseUrl;
    private final int expiracaoPadraoSegundos;

    public CobrancaService(CobrancaPixRepository cobrancaPixRepository, ChavePixRepository chavePixRepository,
            BancoCentralClient bancoCentralClient, MensagemService mensagemService, AuditoriaService auditoriaService,
            ExpiracaoService expiracaoService,
            @Value("${tccbank.public-base-url}") String publicBaseUrl,
            @Value("${tccbank.cobranca-expiracao-padrao-s}") int expiracaoPadraoSegundos) {
        this.cobrancaPixRepository = cobrancaPixRepository;
        this.chavePixRepository = chavePixRepository;
        this.bancoCentralClient = bancoCentralClient;
        this.mensagemService = mensagemService;
        this.auditoriaService = auditoriaService;
        this.expiracaoService = expiracaoService;
        this.publicBaseUrl = publicBaseUrl;
        this.expiracaoPadraoSegundos = expiracaoPadraoSegundos;
    }

    public CobrancaResponse criar(CobrancaRequest dados) {
        // 1. Validar valor e chave do lojista
        if (dados.valor() <= 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "O valor deve ser maior que zero");
        }
        ChavePix chave = chavePixRepository.findByValor(dados.chave())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "A chave " + dados.chave() + " não pertence a este PSP"));
        if (!chave.isAtiva()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "A chave " + dados.chave() + " está inativa");
        }

        // 2 e 3. Gerar txid e salvar a cobrança PENDENTE
        int segundos = dados.expiracaoSegundos() != null ? dados.expiracaoSegundos() : expiracaoPadraoSegundos;
        LocalDateTime agora = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        CobrancaPix cobranca = new CobrancaPix();
        cobranca.setTxid(UUID.randomUUID().toString().replace("-", ""));
        cobranca.setValor(dados.valor());
        cobranca.setDescricao(dados.descricao());
        cobranca.setChaveDestino(chave.getValor());
        cobranca.setStatus(StatusPix.PENDENTE);
        cobranca.setDataCriacao(agora);
        cobranca.setExpiracao(agora.plusSeconds(segundos));
        cobranca.setChavePix(chave);
        cobranca = cobrancaPixRepository.save(cobranca);

        // 4. "Criar Transação" no BancoCentral; se falhar, desfaz a cobrança
        TransacaoBCRequest transacao = new TransacaoBCRequest(cobranca.getTxid(), cobranca.getValor(), cobranca.getChaveDestino());
        try {
            bancoCentralClient.criarTransacao(transacao);
        } catch (ResponseStatusException e) {
            cobrancaPixRepository.delete(cobranca);
            mensagemService.registrar(MensagemTipo.COBRANCA, transacao, StatusSPI.REJEITADA, cobranca.getId());
            auditoriaService.registrar("COBRANCA_CANCELADA", "txid " + cobranca.getTxid() + ": " + e.getReason(), cobranca.getId());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "O BancoCentral não criou a transação: " + e.getReason());
        }

        // 5. Registrar mensagem e auditoria
        mensagemService.registrar(MensagemTipo.COBRANCA, transacao, StatusSPI.PROCESSADA, cobranca.getId());
        auditoriaService.registrar("COBRANCA_CRIADA",
                "txid " + cobranca.getTxid() + " valor " + formatarValor(cobranca.getValor()), cobranca.getId());
        return paraResposta(cobranca);
    }

    public List<CobrancaResponse> listar() {
        return cobrancaPixRepository.findAllByOrderByDataCriacaoDesc().stream().map(this::paraResposta).toList();
    }

    /** Antes de responder, se a cobrança está PENDENTE e vencida, marca EXPIRADA. */
    public CobrancaResponse consultar(String txid) {
        CobrancaPix cobranca = buscar(txid);
        if (expiracaoService.estaVencida(cobranca)) {
            expiracaoService.expirar(txid);
            cobranca = buscar(txid);
        }
        return paraResposta(cobranca);
    }

    /** PNG 300x300 cujo conteúdo é a URL absoluta da página de pagamento. */
    public byte[] gerarQrCode(String txid) {
        CobrancaPix cobranca = buscar(txid);
        try {
            BitMatrix matriz = new QRCodeWriter().encode(payLink(cobranca), BarcodeFormat.QR_CODE, 300, 300);
            ByteArrayOutputStream png = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matriz, "PNG", png);
            return png.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("Falha ao gerar o QR Code do txid " + txid, e);
        }
    }

    private CobrancaPix buscar(String txid) {
        return cobrancaPixRepository.findByTxid(txid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cobrança " + txid + " não encontrada"));
    }

    private CobrancaResponse paraResposta(CobrancaPix cobranca) {
        String payload = "TCCBANK|TXID=" + cobranca.getTxid()
                + "|VALOR=" + formatarValor(cobranca.getValor())
                + "|CHAVE=" + cobranca.getChaveDestino()
                + "|EXP=" + cobranca.getExpiracao();
        return new CobrancaResponse(
                cobranca.getTxid(),
                cobranca.getStatus(),
                cobranca.getValor(),
                cobranca.getDescricao(),
                cobranca.getChaveDestino(),
                cobranca.getChavePix().getConta().getCliente().getNome(),
                cobranca.getExpiracao(),
                cobranca.getDataCriacao(),
                payload,
                payLink(cobranca),
                publicBaseUrl + "/cobrancas/" + cobranca.getTxid() + "/qrcode");
    }

    private String payLink(CobrancaPix cobranca) {
        return publicBaseUrl + "/pay/" + cobranca.getTxid();
    }

    private static String formatarValor(Double valor) {
        return String.format(Locale.ROOT, "%.2f", valor);
    }
}
