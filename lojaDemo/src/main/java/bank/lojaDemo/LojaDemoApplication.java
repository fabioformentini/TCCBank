package bank.lojaDemo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// Sem autenticação nesta versão (fora de escopo): desliga o usuário padrão gerado pelo Spring Security.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class LojaDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(LojaDemoApplication.class, args);
    }
}
