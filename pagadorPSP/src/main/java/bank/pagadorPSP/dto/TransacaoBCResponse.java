package bank.pagadorPSP.dto;

/** Dados da transação fornecidos pelo BancoCentral ("Fornecer Dados", Figura 3). */
public record TransacaoBCResponse(String txid, Double valor, String status, String recebedorISPB, String recebedorNome) {
}
