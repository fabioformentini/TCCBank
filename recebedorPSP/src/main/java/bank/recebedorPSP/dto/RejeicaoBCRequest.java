package bank.recebedorPSP.dto;

/** Corpo de POST {CENTRAL}/rejeitar-pagamento. motivo: RECUSADA_PELO_PAGADOR ou EXPIRADA. */
public record RejeicaoBCRequest(String txid, String pagadorISPB, String motivo) {
}
