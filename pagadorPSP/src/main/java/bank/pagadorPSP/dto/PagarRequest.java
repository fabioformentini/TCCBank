package bank.pagadorPSP.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Corpo de POST /pagar. chaveDestino é opcional: a página de pagamento envia a
 * chave lida da cobrança (como o app do banco faria ao ler o QR Code).
 */
public record PagarRequest(
        @NotBlank(message = "é obrigatório") String txid,
        @NotNull(message = "é obrigatório") UUID contaId,
        String chaveDestino) {
}
