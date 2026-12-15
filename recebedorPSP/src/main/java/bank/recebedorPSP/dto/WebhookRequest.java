package bank.recebedorPSP.dto;

import jakarta.validation.constraints.NotBlank;

/** Notificação assíncrona enviada pelo BancoCentral. status: REALIZADO ou REJEITADA. */
public record WebhookRequest(
        @NotBlank(message = "é obrigatório") String txid,
        @NotBlank(message = "é obrigatório") String status) {
}
