package bank.lojaDemo.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.ObjectMapper;

import bank.lojaDemo.model.Produto;
import lombok.RequiredArgsConstructor;

/** Páginas da loja. O catálogo fixo é injetado no HTML como JSON. */
@RestController
@RequiredArgsConstructor
public class PaginaController {

    private final ObjectMapper objectMapper;

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public String vitrine() throws IOException {
        return pagina("vitrine.html");
    }

    @GetMapping(value = "/checkout/{id}", produces = MediaType.TEXT_HTML_VALUE)
    public String checkout(@PathVariable Long id) throws IOException {
        return pagina("checkout.html");
    }

    @GetMapping(value = "/admin", produces = MediaType.TEXT_HTML_VALUE)
    public String admin() throws IOException {
        return pagina("admin.html");
    }

    private String pagina(String arquivo) throws IOException {
        String html = new ClassPathResource("paginas/" + arquivo).getContentAsString(StandardCharsets.UTF_8);
        return html.replace("__PRODUTOS__", objectMapper.writeValueAsString(Produto.CATALOGO));
    }
}
