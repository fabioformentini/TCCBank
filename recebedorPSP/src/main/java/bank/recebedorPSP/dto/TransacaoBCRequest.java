package bank.recebedorPSP.dto;

/** Corpo de POST {CENTRAL}/transacoes ("Criar Transação", Figura 3). */
public record TransacaoBCRequest(String txid, Double valor, String chaveDestino) {
}
