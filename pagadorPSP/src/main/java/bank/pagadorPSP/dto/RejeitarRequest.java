package bank.pagadorPSP.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

/** Corpo de POST /rejeitar. contaId e chaveDestino são opcionais. */
public record RejeitarRequest(
        @NotBlank(message = "é obrigatório") String txid,
        UUID contaId,
        String chaveDestino) {
}
