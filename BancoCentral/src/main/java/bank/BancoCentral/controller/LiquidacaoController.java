package bank.BancoCentral.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import bank.BancoCentral.dto.CriarTransacaoRequest;
import bank.BancoCentral.dto.ProcessarPagamentoRequest;
import bank.BancoCentral.dto.RejeitarPagamentoRequest;
import bank.BancoCentral.dto.TransacaoResponse;
import bank.BancoCentral.model.TransacaoLiquidacao;
import bank.BancoCentral.service.LiquidacaoService;
import bank.BancoCentral.service.WebhookNotificador;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class LiquidacaoController {

    private final LiquidacaoService liquidacaoService;
    private final WebhookNotificador webhookNotificador;

    @PostMapping("/transacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public TransacaoResponse criar(@Valid @RequestBody CriarTransacaoRequest dados) {
        return liquidacaoService.criar(dados);
    }

    @GetMapping("/transacoes")
    public List<TransacaoResponse> listar() {
        return liquidacaoService.listar();
    }

    @GetMapping("/transacoes/{txid}")
    public TransacaoResponse consultar(@PathVariable String txid) {
        return liquidacaoService.consultar(txid);
    }

    /**
     * Iniciação síncrona: o pagadorPSP espera esta resposta. A confirmação ao
     * recebedorPSP sai depois, em outra thread (webhook assíncrono).
     */
    @PostMapping("/processar-pagamento")
    public Map<String, String> processarPagamento(@Valid @RequestBody ProcessarPagamentoRequest ordem) {
        TransacaoLiquidacao liquidada = liquidacaoService.processarPagamento(ordem);
        webhookNotificador.notificar(liquidada, "REALIZADO");
        return Map.of("txid", liquidada.getTxid(), "status", "PROCESSADA");
    }

    /**
     * Rejeição pelo pagador ou expiração. Na rejeição pelo pagador o recebedorPSP é
     * avisado por webhook assíncrono; na expiração não, pois foi ele quem avisou.
     */
    @PostMapping("/rejeitar-pagamento")
    public Map<String, String> rejeitarPagamento(@Valid @RequestBody RejeitarPagamentoRequest pedido) {
        TransacaoLiquidacao rejeitada = liquidacaoService.rejeitarPagamento(pedido);
        if (!"EXPIRADA".equals(pedido.motivo())) {
            webhookNotificador.notificar(rejeitada, "REJEITADA");
        }
        return Map.of("txid", rejeitada.getTxid(), "status", "REJEITADA");
    }
}
