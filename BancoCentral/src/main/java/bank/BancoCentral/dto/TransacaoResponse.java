package bank.BancoCentral.dto;

import java.time.LocalDateTime;

import bank.BancoCentral.model.StatusSPI;
import bank.BancoCentral.model.TransacaoLiquidacao;

/** Dados da transação fornecidos aos PSPs ("Fornecer Dados", Figura 3). ISPBs como código. */
public record TransacaoResponse(
        String txid,
        Double valor,
        StatusSPI status,
        String recebedorISPB,
        String recebedorNome,
        String pagadorISPB,
        LocalDateTime dataCriacao,
        LocalDateTime dataLiquidacao) {

    public static TransacaoResponse de(TransacaoLiquidacao t) {
        return new TransacaoResponse(
                t.getTxid(),
                t.getValor(),
                t.getStatus(),
                t.getRecebedorISPB().getCodigoISPB(),
                t.getRecebedorISPB().getNome(),
                t.getPagadorISPB() != null ? t.getPagadorISPB().getCodigoISPB() : null,
                t.getDataCriacao(),
                t.getDataLiquidacao());
    }
}
