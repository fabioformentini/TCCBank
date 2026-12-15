package bank.pagadorPSP.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tela de administração do pagadorPSP. */
@RestController
public class PaginaController {

    @GetMapping(value = "/admin", produces = MediaType.TEXT_HTML_VALUE)
    public String admin() throws IOException {
        return new ClassPathResource("paginas/admin.html").getContentAsString(StandardCharsets.UTF_8);
    }
}
