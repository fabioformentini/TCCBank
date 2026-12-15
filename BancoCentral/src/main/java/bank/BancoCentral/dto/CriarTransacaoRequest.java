package bank.BancoCentral.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** "Criar Transação" (Figura 3), enviado pelo recebedorPSP ao emitir a cobrança. */
public record CriarTransacaoRequest(
        @NotBlank(message = "é obrigatório") String txid,
        @NotNull(message = "é obrigatório") @Positive(message = "deve ser maior que zero") Double valor,
        @NotBlank(message = "é obrigatório") String chaveDestino) {
}
