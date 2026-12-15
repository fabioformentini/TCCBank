package bank.recebedorPSP.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import bank.recebedorPSP.dto.WebhookRequest;
import bank.recebedorPSP.model.TransacaoPix;
import bank.recebedorPSP.service.WebhookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class WebhookController {

    private final WebhookService webhookService;

    @PostMapping("/webhook/pagamento")
    public Map<String, String> receber(@Valid @RequestBody WebhookRequest webhook) {
        webhookService.processar(webhook);
        return Map.of("txid", webhook.txid(), "recebido", "true");
    }

    @GetMapping("/transacoes")
    public List<TransacaoPix> transacoes() {
        return webhookService.listarTransacoes();
    }
}
