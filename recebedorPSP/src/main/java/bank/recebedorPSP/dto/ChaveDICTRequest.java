package bank.recebedorPSP.dto;

/** Corpo enviado ao BancoCentral em POST /dict/chaves. */
public record ChaveDICTRequest(String tipo, String valor, String contaBanco, String agencia, String ispb) {
}
