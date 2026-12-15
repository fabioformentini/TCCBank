package bank.lojaDemo.client;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import bank.lojaDemo.dto.CobrancaRequest;
import bank.lojaDemo.dto.CobrancaResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * Integração da loja com a API pública do recebedorPSP, como faria um aluno.
 * O endereço vem da variável RECEBEDOR_BASEURL.
 */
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

    public CobrancaResponse criarCobranca(CobrancaRequest cobranca) {
        log.info("[SPI] lojaDemo -> recebedorPSP POST /cobrancas valor={}", cobranca.valor());
        try {
            return restClient.post().uri("/cobrancas").body(cobranca).retrieve().body(CobrancaResponse.class);
        } catch (RestClientResponseException e) {
            throw repassarErro(e);
        } catch (RestClientException e) {
            throw falhaDeComunicacao(e);
        }
    }

    public CobrancaResponse consultarCobranca(String txid) {
        log.info("[SPI] lojaDemo -> recebedorPSP GET /cobrancas/{} txid={}", txid, txid);
        try {
            return restClient.get().uri("/cobrancas/{txid}", txid).retrieve().body(CobrancaResponse.class);
        } catch (RestClientResponseException e) {
            throw repassarErro(e);
        } catch (RestClientException e) {
            throw falhaDeComunicacao(e);
        }
    }

    private ResponseStatusException repassarErro(RestClientResponseException e) {
        String mensagem = "recebedorPSP respondeu " + e.getStatusCode().value();
        try {
            Map<?, ?> corpo = e.getResponseBodyAs(Map.class);
            if (corpo != null && corpo.get("erro") != null) {
                mensagem = corpo.get("erro").toString();
            }
        } catch (RuntimeException leitura) {
            log.warn("[SPI] Resposta do recebedorPSP sem JSON de erro: {}", leitura.getMessage());
        }
        log.warn("[SPI] recebedorPSP respondeu {}: {}", e.getStatusCode().value(), mensagem);
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Erro no recebedorPSP: " + mensagem);
    }

    private ResponseStatusException falhaDeComunicacao(RestClientException e) {
        log.error("[SPI] Falha ao comunicar com o recebedorPSP: {}", e.getMessage());
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Falha ao comunicar com o recebedorPSP: " + e.getMessage());
    }
}
