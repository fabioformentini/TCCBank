package bank.BancoCentral.dto;

import bank.BancoCentral.model.ChaveTipo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Registro de chave enviado pelos PSPs em POST /dict/chaves. */
public record ChaveDICTRequest(
        @NotNull(message = "é obrigatório") ChaveTipo tipo,
        @NotBlank(message = "é obrigatório") @Size(max = 250) String valor,
        @NotBlank(message = "é obrigatório") @Size(max = 250) String contaBanco,
        @NotBlank(message = "é obrigatório") @Size(max = 250) String agencia,
        @NotBlank(message = "é obrigatório") @Size(max = 250) String ispb) {
}
