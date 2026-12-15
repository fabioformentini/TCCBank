package bank.recebedorPSP.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
        @NotBlank(message = "é obrigatório") @Size(max = 250) String nome,
        @NotBlank(message = "é obrigatório") @Size(max = 250) String registro,
        @Email(message = "e-mail inválido") @Size(max = 250) String email,
        @Size(max = 25, message = "máximo de 25 caracteres") String telefone) {
}
