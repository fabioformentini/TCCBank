package bank.recebedorPSP.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Páginas HTML do recebedorPSP: administração e página de pagamento (simula o app
 * do banco do consumidor após ler o QR Code). O endereço público do pagadorPSP é
 * injetado pelo servidor, nunca fixo no HTML.
 */
@RestController
public class PaginaController {

    private final String pagadorPublicUrl;

    public PaginaController(@Value("${tccbank.pagador-public-url}") String pagadorPublicUrl) {
        this.pagadorPublicUrl = pagadorPublicUrl;
    }

    @GetMapping(value = "/admin", produces = MediaType.TEXT_HTML_VALUE)
    public String admin() throws IOException {
        return new ClassPathResource("paginas/admin.html").getContentAsString(StandardCharsets.UTF_8);
    }

    @GetMapping(value = "/pay/{txid}", produces = MediaType.TEXT_HTML_VALUE)
    public String paginaDePagamento(@PathVariable String txid) throws IOException {
        String html = new ClassPathResource("paginas/pay.html").getContentAsString(StandardCharsets.UTF_8);
        return html.replace("__PAGADOR_PUBLIC_URL__", pagadorPublicUrl);
    }
}
