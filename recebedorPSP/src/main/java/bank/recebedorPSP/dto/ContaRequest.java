package bank.recebedorPSP.dto;

import java.util.UUID;

import bank.recebedorPSP.model.ContaTipo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record ContaRequest(
        @NotBlank(message = "é obrigatório") @Size(max = 250) String numero,
        @NotBlank(message = "é obrigatório") @Size(max = 250) String agencia,
        @NotNull(message = "é obrigatório") @PositiveOrZero(message = "não pode ser negativo") Double saldo,
        @NotNull(message = "é obrigatório") ContaTipo tipo,
        @NotNull(message = "é obrigatório") UUID clienteId) {
}
