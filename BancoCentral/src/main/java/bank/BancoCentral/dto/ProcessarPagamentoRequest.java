package bank.BancoCentral.dto;

import jakarta.validation.constraints.NotBlank;

/** Ordem de pagamento enviada pelo pagadorPSP. */
public record ProcessarPagamentoRequest(
        @NotBlank(message = "é obrigatório") String txid,
        @NotBlank(message = "é obrigatório") String pagadorISPB) {
}
