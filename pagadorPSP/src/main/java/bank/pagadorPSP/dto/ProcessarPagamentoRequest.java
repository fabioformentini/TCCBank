package bank.pagadorPSP.dto;

/** Corpo de POST {CENTRAL}/processar-pagamento. */
public record ProcessarPagamentoRequest(String txid, String pagadorISPB) {
}
