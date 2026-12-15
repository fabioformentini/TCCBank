package bank.BancoCentral;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableAsync;

// Sem autenticação nesta versão (fora de escopo): desliga o usuário padrão gerado pelo Spring Security.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@EnableAsync // webhooks enviados em outra thread
public class BancoCentralApplication {

    public static void main(String[] args) {
        SpringApplication.run(BancoCentralApplication.class, args);
    }
}
