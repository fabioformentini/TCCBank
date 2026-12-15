package bank.recebedorPSP.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import bank.recebedorPSP.client.BancoCentralClient;
import bank.recebedorPSP.dto.RejeicaoBCRequest;
import bank.recebedorPSP.model.CobrancaPix;
import bank.recebedorPSP.model.MensagemTipo;
import bank.recebedorPSP.model.StatusPix;
import bank.recebedorPSP.model.StatusSPI;
import bank.recebedorPSP.repository.CobrancaPixRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Expiração de cobranças PENDENTES vencidas: a cada 10 s e também na consulta
 * GET /cobrancas/{txid}. O BancoCentral é avisado com motivo EXPIRADA.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExpiracaoService {

    private final CobrancaPixRepository cobrancaPixRepository;
    private final BancoCentralClient bancoCentralClient;
    private final MensagemService mensagemService;
    private final AuditoriaService auditoriaService;
    private final TransactionTemplate transactionTemplate;

    @Scheduled(fixedDelay = 10000)
    public void expirarVencidas() {
        List<CobrancaPix> vencidas = cobrancaPixRepository.findByStatusAndExpiracaoBefore(StatusPix.PENDENTE, LocalDateTime.now());
        for (CobrancaPix cobranca : vencidas) {
            expirar(cobranca.getTxid());
        }
    }

    public boolean estaVencida(CobrancaPix cobranca) {
        return cobranca.getStatus() == StatusPix.PENDENTE && cobranca.getExpiracao().isBefore(LocalDateTime.now());
    }

    /** Avisa o BancoCentral e marca a cobrança como EXPIRADA. */
    public void expirar(String txid) {
        RejeicaoBCRequest aviso = new RejeicaoBCRequest(txid, null, "EXPIRADA");
        try {
            bancoCentralClient.rejeitarPagamento(aviso);
        } catch (ResponseStatusException e) {
            if (e.getStatusCode().value() == HttpStatus.CONFLICT.value()) {
                // A transação já foi liquidada ou recusada no BancoCentral: o webhook vai decidir o estado final.
                log.info("Cobrança {} vencida, mas a transação já não está pendente no BancoCentral; aguardando webhook", txid);
                return;
            }
            // BancoCentral fora do ar ou sem a transação: a expiração local segue mesmo assim.
            log.warn("Cobrança {} expirada sem confirmação do BancoCentral: {}", txid, e.getReason());
            mensagemService.registrar(MensagemTipo.REJEICAO, aviso, StatusSPI.REJEITADA, null);
        }

        CobrancaPix expirada = transactionTemplate.execute(status -> {
            CobrancaPix cobranca = cobrancaPixRepository.findByTxidParaAtualizar(txid).orElseThrow();
            if (cobranca.getStatus() != StatusPix.PENDENTE) {
                return null;
            }
            cobranca.setStatus(StatusPix.EXPIRADA);
            return cobrancaPixRepository.save(cobranca);
        });
        if (expirada != null) {
            mensagemService.registrar(MensagemTipo.REJEICAO, aviso, StatusSPI.PROCESSADA, expirada.getId());
            auditoriaService.registrar("COBRANCA_EXPIRADA", "txid " + txid + " venceu em " + expirada.getExpiracao(), expirada.getId());
        }
    }
}
