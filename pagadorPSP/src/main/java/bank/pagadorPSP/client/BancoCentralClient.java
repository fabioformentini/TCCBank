package bank.pagadorPSP.client;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import bank.pagadorPSP.dto.ChaveDICTRequest;
import bank.pagadorPSP.dto.RejeicaoBCRequest;
import bank.pagadorPSP.dto.ProcessarPagamentoRequest;
import bank.pagadorPSP.dto.TransacaoBCResponse;
import lombok.extern.slf4j.Slf4j;

/**
 * Cliente HTTP para o BancoCentral (operador do SPI e do DICT).
 * O endereço vem da variável CENTRAL_BASEURL.
 * Erros do BancoCentral são repassados com o mesmo status (4xx) ou como 502.
 */
@Slf4j
@Component
public class BancoCentralClient {

    private static final String ORIGEM = "pagadorPSP";

    private final RestClient restClient;

    public BancoCentralClient(@Value("${tccbank.central-baseurl}") String centralBaseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(10000);
        this.restClient = RestClient.builder().baseUrl(centralBaseUrl).requestFactory(factory).build();
    }

    public void registrarChave(ChaveDICTRequest chave) {
        log.info("[SPI] {} -> BancoCentral POST /dict/chaves chave={}", ORIGEM, chave.valor());
        try {
            restClient.post().uri("/dict/chaves").body(chave).retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw repassarErro(e);
        } catch (RestClientException e) {
            throw falhaDeComunicacao(e);
        }
    }

    public void removerChave(String valor) {
        log.info("[SPI] {} -> BancoCentral DELETE /dict/chaves/{} ", ORIGEM, valor);
        try {
            restClient.delete().uri("/dict/chaves/{valor}", valor).retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw repassarErro(e);
        } catch (RestClientException e) {
            throw falhaDeComunicacao(e);
        }
    }

    /** "Solicitar Dados da Transação" (Figura 3). */
    public TransacaoBCResponse consultarTransacao(String txid) {
        log.info("[SPI] {} -> BancoCentral GET /transacoes/{} txid={}", ORIGEM, txid, txid);
        try {
            return restClient.get().uri("/transacoes/{txid}", txid).retrieve().body(TransacaoBCResponse.class);
        } catch (RestClientResponseException e) {
            throw repassarErro(e);
        } catch (RestClientException e) {
            throw falhaDeComunicacao(e);
        }
    }

    /** "Confirmar Pagamento" (Figura 3): chamada síncrona; o BancoCentral liquida e responde. */
    public void processarPagamento(ProcessarPagamentoRequest pedido) {
        log.info("[SPI] {} -> BancoCentral POST /processar-pagamento txid={}", ORIGEM, pedido.txid());
        try {
            restClient.post().uri("/processar-pagamento").body(pedido).retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw repassarErro(e);
        } catch (RestClientException e) {
            throw falhaDeComunicacao(e);
        }
    }

    /** Rejeição (Figura 4) ou aviso de expiração da cobrança. */
    public void rejeitarPagamento(RejeicaoBCRequest rejeicao) {
        log.info("[SPI] {} -> BancoCentral POST /rejeitar-pagamento txid={} motivo={}", ORIGEM, rejeicao.txid(), rejeicao.motivo());
        try {
            restClient.post().uri("/rejeitar-pagamento").body(rejeicao).retrieve().toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw repassarErro(e);
        } catch (RestClientException e) {
            throw falhaDeComunicacao(e);
        }
    }

    /** Usado pelo seed para esperar o BancoCentral subir e conhecer este participante. */
    public boolean participanteCadastrado(String ispb) {
        try {
            Map<?, ?>[] participantes = restClient.get().uri("/participantes").retrieve().body(Map[].class);
            if (participantes == null) {
                return false;
            }
            for (Map<?, ?> participante : participantes) {
                if (ispb.equals(participante.get("codigoISPB"))) {
                    return true;
                }
            }
            return false;
        } catch (RestClientException e) {
            log.info("[SPI] BancoCentral ainda indisponível: {}", e.getMessage());
            return false;
        }
    }

    private ResponseStatusException repassarErro(RestClientResponseException e) {
        String mensagem = extrairMensagem(e);
        log.warn("[SPI] BancoCentral respondeu {}: {}", e.getStatusCode().value(), mensagem);
        if (e.getStatusCode().is5xxServerError()) {
            return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Erro no BancoCentral: " + mensagem);
        }
        return new ResponseStatusException(e.getStatusCode(), mensagem);
    }

    private ResponseStatusException falhaDeComunicacao(RestClientException e) {
        log.error("[SPI] Falha ao comunicar com o BancoCentral: {}", e.getMessage());
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "Falha ao comunicar com o BancoCentral: " + e.getMessage());
    }

    private String extrairMensagem(RestClientResponseException e) {
        try {
            Map<?, ?> corpo = e.getResponseBodyAs(Map.class);
            if (corpo != null && corpo.get("erro") != null) {
                return corpo.get("erro").toString();
            }
        } catch (RuntimeException leitura) {
            log.warn("[SPI] Resposta do BancoCentral sem JSON de erro: {}", leitura.getMessage());
        }
        return "BancoCentral respondeu " + e.getStatusCode().value();
    }
}
