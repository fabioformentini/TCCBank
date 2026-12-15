package bank.recebedorPSP.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import bank.recebedorPSP.dto.WebhookRequest;
import bank.recebedorPSP.model.CobrancaPix;
import bank.recebedorPSP.model.Conta;
import bank.recebedorPSP.model.MensagemTipo;
import bank.recebedorPSP.model.StatusPix;
import bank.recebedorPSP.model.StatusSPI;
import bank.recebedorPSP.model.TransacaoPix;
import bank.recebedorPSP.repository.CobrancaPixRepository;
import bank.recebedorPSP.repository.ContaRepository;
import bank.recebedorPSP.repository.TransacaoPixRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Confirmação assíncrona enviada pelo BancoCentral ("Registrar Transação", Figura 3).
 * É idempotente: um webhook repetido não altera nada.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookService {

    private final CobrancaPixRepository cobrancaPixRepository;
    private final ContaRepository contaRepository;
    private final TransacaoPixRepository transacaoPixRepository;
    private final MensagemService mensagemService;
    private final AuditoriaService auditoriaService;

    @Transactional
    public void processar(WebhookRequest webhook) {
        log.info("[SPI] BancoCentral -> recebedorPSP POST /webhook/pagamento txid={} status={}", webhook.txid(), webhook.status());
        if (!List.of("REALIZADO", "REJEITADA").contains(webhook.status())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status deve ser REALIZADO ou REJEITADA");
        }
        StatusPix novoStatus = StatusPix.valueOf(webhook.status());
        CobrancaPix cobranca = cobrancaPixRepository.findByTxidParaAtualizar(webhook.txid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cobrança " + webhook.txid() + " não encontrada"));

        if (cobranca.getStatus() != StatusPix.PENDENTE) {
            auditoriaService.registrar("WEBHOOK_DUPLICADO",
                    "txid " + cobranca.getTxid() + " já estava " + cobranca.getStatus() + "; webhook " + novoStatus + " ignorado",
                    cobranca.getId());
            return;
        }

        Conta contaLojista = cobranca.getChavePix().getConta();
        LocalDateTime agora = LocalDateTime.now();
        cobranca.setStatus(novoStatus);

        TransacaoPix transacao = new TransacaoPix();
        transacao.setTxid(cobranca.getTxid());
        transacao.setValor(cobranca.getValor());
        transacao.setChaveDestino(cobranca.getChaveDestino());
        transacao.setStatus(novoStatus);
        transacao.setDataCriacao(agora);
        transacao.setDataConclusao(agora);
        transacao.setContaRecebedora(contaLojista);

        if (novoStatus == StatusPix.REALIZADO) {
            contaLojista.setSaldo(contaLojista.getSaldo() + cobranca.getValor());
            contaRepository.save(contaLojista);
        }
        cobrancaPixRepository.save(cobranca);
        transacao = transacaoPixRepository.save(transacao);

        mensagemService.registrar(MensagemTipo.WEBHOOK, webhook, StatusSPI.PROCESSADA, transacao.getId());
        auditoriaService.registrar(novoStatus == StatusPix.REALIZADO ? "PAGAMENTO_CONFIRMADO" : "PAGAMENTO_RECUSADO",
                "txid " + cobranca.getTxid() + (novoStatus == StatusPix.REALIZADO
                        ? ": crédito na conta " + contaLojista.getAgencia() + "/" + contaLojista.getNumero()
                        : ": cobrança recusada pelo pagador"),
                transacao.getId());
    }

    public List<TransacaoPix> listarTransacoes() {
        return transacaoPixRepository.findAllByOrderByDataCriacaoDesc();
    }
}
