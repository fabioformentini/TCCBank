package bank.lojaDemo.dto;

/** Corpo de POST {RECEBEDOR}/cobrancas. */
public record CobrancaRequest(Double valor, String descricao, String chave, Integer expiracaoSegundos) {
}
