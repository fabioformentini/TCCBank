package bank.recebedorPSP;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Sem autenticação nesta versão (fora de escopo): desliga o usuário padrão gerado pelo Spring Security.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableScheduling // expiração periódica das cobranças
public class RecebedorPSPApplication {

    public static void main(String[] args) {
        SpringApplication.run(RecebedorPSPApplication.class, args);
    }
}
