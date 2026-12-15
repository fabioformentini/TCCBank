package bank.BancoCentral.dto;

import bank.BancoCentral.model.ParticipanteTipo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ParticipanteRequest(
        @NotBlank(message = "é obrigatório") @Size(max = 250) String nome,
        @NotBlank(message = "é obrigatório") @Size(max = 25, message = "máximo de 25 caracteres") String codigoISPB,
        @NotNull(message = "é obrigatório") ParticipanteTipo tipo,
        @NotNull(message = "é obrigatório") Double saldoContaRes,
        @NotNull(message = "é obrigatório") Boolean ativo) {
}
