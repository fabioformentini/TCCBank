package bank.lojaDemo.dto;

/** Campos da cobrança do recebedorPSP usados pela loja. */
public record CobrancaResponse(String txid, String status, String payload, String expiracao) {
}
