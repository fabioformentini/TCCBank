package bank.recebedorPSP.dto;

import java.util.UUID;

import bank.recebedorPSP.model.ChavePixTipo;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Para o tipo EVP o valor pode ficar vazio: um UUID aleatório é gerado. */
public record ChavePixRequest(
        @NotNull(message = "é obrigatório") ChavePixTipo tipo,
        @Size(max = 250) String valor,
        Boolean ativa,
        @NotNull(message = "é obrigatório") UUID contaId) {
}
