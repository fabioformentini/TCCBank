package bank.lojaDemo.dto;

import java.time.LocalDateTime;

import bank.lojaDemo.model.Pedido;
import bank.lojaDemo.model.PedidoStatus;

/**
 * Pedido com os dados da cobrança Pix para o checkout. Os campos da cobrança
 * ficam nulos na listagem do admin.
 */
public record PedidoResponse(
        Long id,
        String produto,
        Double valor,
        PedidoStatus status,
        String txid,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm,
        String payload,
        String expiracao,
        String payLink,
        String qrCodeUrl) {

    public static PedidoResponse semCobranca(Pedido p) {
        return new PedidoResponse(p.getId(), p.getProduto(), p.getValor(), p.getStatus(), p.getTxid(),
                p.getCriadoEm(), p.getAtualizadoEm(), null, null, null, null);
    }

    public static PedidoResponse comCobranca(Pedido p, CobrancaResponse c, String recebedorPublicUrl) {
        return new PedidoResponse(p.getId(), p.getProduto(), p.getValor(), p.getStatus(), p.getTxid(),
                p.getCriadoEm(), p.getAtualizadoEm(), c.payload(), c.expiracao(),
                recebedorPublicUrl + "/pay/" + p.getTxid(),
                recebedorPublicUrl + "/cobrancas/" + p.getTxid() + "/qrcode");
    }
}
