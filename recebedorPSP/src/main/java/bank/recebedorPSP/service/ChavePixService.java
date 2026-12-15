package bank.recebedorPSP.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import bank.recebedorPSP.client.BancoCentralClient;
import bank.recebedorPSP.dto.ChaveDICTRequest;
import bank.recebedorPSP.dto.ChavePixRequest;
import bank.recebedorPSP.model.ChavePix;
import bank.recebedorPSP.model.ChavePixTipo;
import bank.recebedorPSP.model.Conta;
import bank.recebedorPSP.model.MensagemTipo;
import bank.recebedorPSP.model.StatusSPI;
import bank.recebedorPSP.repository.ChavePixRepository;
import bank.recebedorPSP.repository.CobrancaPixRepository;
import lombok.extern.slf4j.Slf4j;

/**
 * Cadastro de chaves Pix (Figura 2): a chave só é salva no PSP depois de
 * registrada no DICT do BancoCentral.
 */
@Slf4j
@Service
public class ChavePixService {

    private final ChavePixRepository chavePixRepository;
    private final CobrancaPixRepository cobrancaPixRepository;
    private final ContaService contaService;
    private final BancoCentralClient bancoCentralClient;
    private final MensagemService mensagemService;
    private final AuditoriaService auditoriaService;
    private final String pspIspb;

    public ChavePixService(ChavePixRepository chavePixRepository, CobrancaPixRepository cobrancaPixRepository, ContaService contaService,
            BancoCentralClient bancoCentralClient, MensagemService mensagemService,
            AuditoriaService auditoriaService, @Value("${tccbank.psp-ispb}") String pspIspb) {
        this.chavePixRepository = chavePixRepository;
        this.cobrancaPixRepository = cobrancaPixRepository;
        this.contaService = contaService;
        this.bancoCentralClient = bancoCentralClient;
        this.mensagemService = mensagemService;
        this.auditoriaService = auditoriaService;
        this.pspIspb = pspIspb;
    }

    public List<ChavePix> listar() {
        return chavePixRepository.findAll(Sort.by("valor"));
    }

    public ChavePix buscar(UUID id) {
        return chavePixRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chave Pix não encontrada"));
    }

    public ChavePix criar(ChavePixRequest dados) {
        Conta conta = contaService.buscar(dados.contaId());
        String valor = dados.valor() == null ? "" : dados.valor().trim();
        if (dados.tipo() == ChavePixTipo.EVP && valor.isEmpty()) {
            valor = UUID.randomUUID().toString();
        }
        if (valor.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "valor: é obrigatório para chaves do tipo " + dados.tipo());
        }
        if (chavePixRepository.existsByValor(valor)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Chave " + valor + " já cadastrada neste PSP");
        }

        // "Cadastrar chave no DICT" (Figura 2): se o BancoCentral recusar, nada é salvo.
        ChaveDICTRequest registroDict = new ChaveDICTRequest(
                dados.tipo().name(), valor, conta.getNumero(), conta.getAgencia(), pspIspb);
        try {
            bancoCentralClient.registrarChave(registroDict);
        } catch (ResponseStatusException e) {
            mensagemService.registrar(MensagemTipo.DICT, registroDict, StatusSPI.REJEITADA, null);
            auditoriaService.registrar("CHAVE_RECUSADA_DICT", "Chave " + valor + ": " + e.getReason(), conta.getId());
            throw e;
        }
        mensagemService.registrar(MensagemTipo.DICT, registroDict, StatusSPI.PROCESSADA, null);

        ChavePix chave = new ChavePix();
        chave.setTipo(dados.tipo());
        chave.setValor(valor);
        chave.setAtiva(dados.ativa() == null || dados.ativa());
        chave.setConta(conta);
        chave = chavePixRepository.save(chave);
        auditoriaService.registrar("CHAVE_CRIADA", "Chave " + valor + " registrada no DICT", chave.getId());
        return chave;
    }

    /**
     * Só o campo "ativa" pode ser alterado. Tipo, valor e conta fazem parte do
     * registro no DICT: para mudá-los, exclua a chave e cadastre outra.
     */
    public ChavePix atualizar(UUID id, ChavePixRequest dados) {
        ChavePix chave = buscar(id);
        boolean mudouValor = dados.valor() != null && !dados.valor().isBlank() && !dados.valor().trim().equals(chave.getValor());
        if (dados.tipo() != chave.getTipo() || mudouValor || !dados.contaId().equals(chave.getConta().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Só é possível ativar ou desativar a chave. Para mudar tipo, valor ou conta, exclua a chave e cadastre outra.");
        }
        chave.setAtiva(dados.ativa() == null || dados.ativa());
        chave = chavePixRepository.save(chave);
        auditoriaService.registrar("CHAVE_ALTERADA", "Chave " + chave.getValor() + (chave.isAtiva() ? " ativada" : " desativada"), chave.getId());
        return chave;
    }

    public void excluir(UUID id) {
        ChavePix chave = buscar(id);
        if (cobrancaPixRepository.existsByChavePixId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A chave possui cobranças emitidas. Desative-a em vez de excluir.");
        }
        Map<String, String> remocaoDict = Map.of("operacao", "REMOCAO", "valor", chave.getValor());
        try {
            bancoCentralClient.removerChave(chave.getValor());
        } catch (ResponseStatusException e) {
            if (e.getStatusCode().value() != 404) {
                mensagemService.registrar(MensagemTipo.DICT, remocaoDict, StatusSPI.REJEITADA, null);
                throw e;
            }
            // A chave já não estava no DICT: segue com a exclusão local.
            log.warn("Chave {} não existia no DICT; removendo apenas do PSP", chave.getValor());
        }
        mensagemService.registrar(MensagemTipo.DICT, remocaoDict, StatusSPI.PROCESSADA, null);
        chavePixRepository.delete(chave);
        auditoriaService.registrar("CHAVE_EXCLUIDA", "Chave " + chave.getValor() + " removida do DICT", chave.getId());
    }
}
