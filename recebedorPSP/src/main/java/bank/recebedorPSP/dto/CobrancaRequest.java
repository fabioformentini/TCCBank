package bank.recebedorPSP.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Pedido de cobrança enviado pela loja. expiracaoSegundos é opcional (default COBRANCA_EXPIRACAO_PADRAO_S). */
public record CobrancaRequest(
        @NotNull(message = "é obrigatório") Double valor,
        @Size(max = 250) String descricao,
        @NotBlank(message = "é obrigatório") String chave,
        @Positive(message = "deve ser maior que zero") Integer expiracaoSegundos) {
}
