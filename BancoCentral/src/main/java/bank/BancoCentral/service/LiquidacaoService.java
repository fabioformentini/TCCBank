package bank.BancoCentral.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import bank.BancoCentral.client.RecebedorClient;
import bank.BancoCentral.dto.CriarTransacaoRequest;
import bank.BancoCentral.dto.ProcessarPagamentoRequest;
import bank.BancoCentral.dto.RejeitarPagamentoRequest;
import bank.BancoCentral.dto.TransacaoResponse;
import bank.BancoCentral.model.ChaveDICT;
import bank.BancoCentral.model.MensagemTipo;
import bank.BancoCentral.model.ParticipanteSPI;
import bank.BancoCentral.model.StatusSPI;
import bank.BancoCentral.model.TransacaoLiquidacao;
import bank.BancoCentral.repository.ParticipanteSPIRepository;
import bank.BancoCentral.repository.TransacaoLiquidacaoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Transações de liquidação do SPI (Figura 3): criação, consulta pelo pagador e
 * liquidação centralizada.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LiquidacaoService {

    private final TransacaoLiquidacaoRepository transacaoLiquidacaoRepository;
    private final ParticipanteSPIRepository participanteSPIRepository;
    private final DictService dictService;
    private final RecebedorClient recebedorClient;
    private final MensagemService mensagemService;
    private final AuditoriaService auditoriaService;
    private final TransactionTemplate transactionTemplate;

    /** "Criar Transação": resolve a chave no DICT para descobrir o participante recebedor. */
    public TransacaoResponse criar(CriarTransacaoRequest dados) {
        log.info("[SPI] recebedorPSP -> BancoCentral POST /transacoes txid={}", dados.txid());
        if (transacaoLiquidacaoRepository.existsByTxid(dados.txid())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe transação com o txid " + dados.txid());
        }
        ChaveDICT chave = dictService.consultar(dados.chaveDestino());
        ParticipanteSPI recebedor = participanteAtivo(chave.getIspb());

        TransacaoLiquidacao transacao = new TransacaoLiquidacao();
        transacao.setTxid(dados.txid());
        transacao.setValor(dados.valor());
        transacao.setRecebedorISPB(recebedor);
        transacao.setStatus(StatusSPI.PENDENTE);
        transacao.setDataCriacao(LocalDateTime.now());
        transacao = transacaoLiquidacaoRepository.save(transacao);

        mensagemService.registrar(MensagemTipo.COBRANCA, dados, StatusSPI.PROCESSADA, transacao);
        auditoriaService.registrar("TRANSACAO_CRIADA",
                "txid " + transacao.getTxid() + " para o ISPB " + recebedor.getCodigoISPB(), transacao.getId());
        return TransacaoResponse.de(transacao);
    }

    public List<TransacaoResponse> listar() {
        return transacaoLiquidacaoRepository.findAllByOrderByDataCriacaoDesc().stream().map(TransacaoResponse::de).toList();
    }

    /** "Identificar Pagador" e "Fornecer Dados": o pagadorPSP consulta a transação pelo txid. */
    public TransacaoResponse consultar(String txid) {
        log.info("[SPI] pagadorPSP -> BancoCentral GET /transacoes/{} txid={}", txid, txid);
        return TransacaoResponse.de(buscar(txid));
    }

    /** "Liquidar Pagamentos": valida o txid no recebedor e movimenta as Contas Reservas. */
    public TransacaoLiquidacao processarPagamento(ProcessarPagamentoRequest ordem) {
        log.info("[SPI] pagadorPSP -> BancoCentral POST /processar-pagamento txid={}", ordem.txid());
        TransacaoLiquidacao transacao = buscar(ordem.txid());
        exigirPendente(transacao);
        ParticipanteSPI pagador = participanteAtivo(ordem.pagadorISPB());

        // Validação do txid no recebedor (Figura 1), feita antes de bloquear a transação
        String statusCobranca = recebedorClient.consultarStatusCobranca(ordem.txid());
        if (!"PENDENTE".equals(statusCobranca)) {
            marcarRejeitada(ordem.txid(), Map.of("txid", ordem.txid(), "motivo", "COBRANCA_" + statusCobranca));
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A cobrança não está pendente no recebedor (status " + statusCobranca + ")");
        }

        TransacaoLiquidacao liquidada = transactionTemplate.execute(status -> {
            TransacaoLiquidacao t = transacaoLiquidacaoRepository.findByTxidParaAtualizar(ordem.txid()).orElseThrow();
            exigirPendente(t);
            t.setStatus(StatusSPI.PROCESSADA);
            t.setPagadorISPB(pagador);
            t.setDataLiquidacao(LocalDateTime.now());
            participanteSPIRepository.ajustarSaldoContaRes(pagador.getId(), -t.getValor());
            participanteSPIRepository.ajustarSaldoContaRes(t.getRecebedorISPB().getId(), t.getValor());
            t = transacaoLiquidacaoRepository.save(t);
            mensagemService.registrar(MensagemTipo.LIQUIDACAO, ordem, StatusSPI.PROCESSADA, t);
            return t;
        });
        auditoriaService.registrar("TRANSACAO_LIQUIDADA",
                "txid " + liquidada.getTxid() + ": ISPB " + pagador.getCodigoISPB() + " -> ISPB "
                        + liquidada.getRecebedorISPB().getCodigoISPB(), liquidada.getId());
        return liquidada;
    }

    /** Rejeição pelo pagador (Figura 4) ou cancelamento por expiração da cobrança. */
    public TransacaoLiquidacao rejeitarPagamento(RejeitarPagamentoRequest pedido) {
        log.info("[SPI] {} -> BancoCentral POST /rejeitar-pagamento txid={} motivo={}",
                "EXPIRADA".equals(pedido.motivo()) ? "recebedorPSP" : "pagadorPSP", pedido.txid(), pedido.motivo());
        exigirPendente(buscar(pedido.txid()));
        TransacaoLiquidacao rejeitada = marcarRejeitada(pedido.txid(), pedido);
        if (rejeitada == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A transação " + pedido.txid() + " não está mais pendente");
        }
        return rejeitada;
    }

    /** Marca a transação como REJEITADA, se ainda estiver PENDENTE. Devolve a transação ou null se já não estava pendente. */
    private TransacaoLiquidacao marcarRejeitada(String txid, Object payload) {
        TransacaoLiquidacao rejeitada = transactionTemplate.execute(status -> {
            TransacaoLiquidacao t = transacaoLiquidacaoRepository.findByTxidParaAtualizar(txid).orElseThrow();
            if (t.getStatus() != StatusSPI.PENDENTE) {
                return null;
            }
            t.setStatus(StatusSPI.REJEITADA);
            t = transacaoLiquidacaoRepository.save(t);
            mensagemService.registrar(MensagemTipo.REJEICAO, payload, StatusSPI.PROCESSADA, t);
            return t;
        });
        if (rejeitada != null) {
            auditoriaService.registrar("TRANSACAO_REJEITADA", "txid " + txid, rejeitada.getId());
        }
        return rejeitada;
    }

    private TransacaoLiquidacao buscar(String txid) {
        return transacaoLiquidacaoRepository.findByTxid(txid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transação " + txid + " não encontrada"));
    }

    private void exigirPendente(TransacaoLiquidacao transacao) {
        if (transacao.getStatus() != StatusSPI.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A transação " + transacao.getTxid() + " não está pendente (status " + transacao.getStatus() + ")");
        }
    }

    private ParticipanteSPI participanteAtivo(String codigoISPB) {
        return participanteSPIRepository.findByCodigoISPB(codigoISPB)
                .filter(ParticipanteSPI::isAtivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "ISPB " + codigoISPB + " não é participante ativo do SPI"));
    }
}
