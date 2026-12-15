package bank.BancoCentral.dto;

/** Corpo do webhook enviado ao recebedorPSP. */
public record WebhookRequest(String txid, String status) {
}
