package bank.BancoCentral.client;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import bank.BancoCentral.dto.WebhookRequest;
import lombok.extern.slf4j.Slf4j;

/** Cliente HTTP para o recebedorPSP. O endereço vem da variável RECEBEDOR_BASEURL. */
@Slf4j
@Component
public class RecebedorClient {

    private final RestClient restClient;

    public RecebedorClient(@Value("${tccbank.recebedor-baseurl}") String recebedorBaseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(10000);
        this.restClient = RestClient.builder().baseUrl(recebedorBaseUrl).requestFactory(factory).build();
    }

    /** Validação do txid no recebedor (Figura 1): devolve o status atual da cobrança. */
    public String consultarStatusCobranca(String txid) {
        log.info("[SPI] BancoCentral -> recebedorPSP GET /cobrancas/{} txid={}", txid, txid);
        try {
            Map<?, ?> cobranca = restClient.get().uri("/cobrancas/{txid}", txid).retrieve().body(Map.class);
            if (cobranca == null || cobranca.get("status") == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "O recebedorPSP não informou o status da cobrança");
            }
            return cobranca.get("status").toString();
        } catch (RestClientResponseException e) {
            log.warn("[SPI] recebedorPSP respondeu {} para o txid {}", e.getStatusCode().value(), txid);
            if (e.getStatusCode().value() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cobrança " + txid + " não encontrada no recebedorPSP");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Erro no recebedorPSP: HTTP " + e.getStatusCode().value());
        } catch (RestClientException e) {
            log.error("[SPI] Falha ao comunicar com o recebedorPSP: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Falha ao comunicar com o recebedorPSP: " + e.getMessage());
        }
    }

    /** Webhook de confirmação (assíncrono). Lança RestClientException em caso de falha. */
    public void enviarWebhook(WebhookRequest webhook) {
        log.info("[SPI] BancoCentral -> recebedorPSP POST /webhook/pagamento txid={} status={}", webhook.txid(), webhook.status());
        restClient.post().uri("/webhook/pagamento").body(webhook).retrieve().toBodilessEntity();
    }
}
