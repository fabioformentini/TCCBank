package bank.recebedorPSP.dto;

import java.time.LocalDateTime;

import bank.recebedorPSP.model.StatusPix;

/**
 * Dados da cobrança devolvidos à loja e à página de pagamento.
 * payload é o "Pix copia e cola" simplificado (não é BR Code EMV real).
 */
public record CobrancaResponse(
        String txid,
        StatusPix status,
        Double valor,
        String descricao,
        String chaveDestino,
        String nomeRecebedor,
        LocalDateTime expiracao,
        LocalDateTime dataCriacao,
        String payload,
        String payLink,
        String qrCodeUrl) {
}
