package bank.BancoCentral.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Rejeição ou cancelamento de uma transação pendente.
 * motivo: RECUSADA_PELO_PAGADOR (envia webhook ao recebedor) ou EXPIRADA (enviada pelo próprio recebedor, sem webhook).
 */
public record RejeitarPagamentoRequest(
        @NotBlank(message = "é obrigatório") String txid,
        String pagadorISPB,
        @NotBlank(message = "é obrigatório") String motivo) {
}
