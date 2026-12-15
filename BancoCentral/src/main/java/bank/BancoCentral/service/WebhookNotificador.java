package bank.BancoCentral.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import bank.BancoCentral.client.RecebedorClient;
import bank.BancoCentral.dto.WebhookRequest;
import bank.BancoCentral.model.MensagemTipo;
import bank.BancoCentral.model.StatusSPI;
import bank.BancoCentral.model.TransacaoLiquidacao;
import lombok.extern.slf4j.Slf4j;

/**
 * Confirmação assíncrona ao recebedorPSP. Roda em outra thread (@Async), depois
 * de WEBHOOK_DELAY_MS, para que a demonstração mostre o estado "aguardando confirmação".
 * Faz até 3 tentativas, com 2 s de intervalo.
 */
@Slf4j
@Component
public class WebhookNotificador {

    private static final int TENTATIVAS = 3;
    private static final long INTERVALO_ENTRE_TENTATIVAS_MS = 2000;

    private final RecebedorClient recebedorClient;
    private final MensagemService mensagemService;
    private final AuditoriaService auditoriaService;
    private final long atrasoMs;

    public WebhookNotificador(RecebedorClient recebedorClient, MensagemService mensagemService,
            AuditoriaService auditoriaService, @Value("${tccbank.webhook-delay-ms}") long atrasoMs) {
        this.recebedorClient = recebedorClient;
        this.mensagemService = mensagemService;
        this.auditoriaService = auditoriaService;
        this.atrasoMs = atrasoMs;
    }

    @Async
    public void notificar(TransacaoLiquidacao transacao, String status) {
        WebhookRequest webhook = new WebhookRequest(transacao.getTxid(), status);
        try {
            Thread.sleep(atrasoMs);
            for (int tentativa = 1; tentativa <= TENTATIVAS; tentativa++) {
                try {
                    recebedorClient.enviarWebhook(webhook);
                    mensagemService.registrar(MensagemTipo.WEBHOOK, webhook, StatusSPI.PROCESSADA, transacao);
                    auditoriaService.registrar("WEBHOOK_ENVIADO",
                            "txid " + transacao.getTxid() + " status " + status + " (tentativa " + tentativa + ")", transacao.getId());
                    return;
                } catch (RestClientException e) {
                    log.warn("[SPI] Webhook txid={} falhou na tentativa {}/{}: {}",
                            transacao.getTxid(), tentativa, TENTATIVAS, e.getMessage());
                    if (tentativa < TENTATIVAS) {
                        Thread.sleep(INTERVALO_ENTRE_TENTATIVAS_MS);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("[SPI] Envio do webhook txid={} interrompido", transacao.getTxid());
        }
        mensagemService.registrar(MensagemTipo.WEBHOOK, webhook, StatusSPI.REJEITADA, transacao);
        auditoriaService.registrar("WEBHOOK_FALHOU",
                "txid " + transacao.getTxid() + ": recebedorPSP não confirmou o webhook " + status, transacao.getId());
    }
}
