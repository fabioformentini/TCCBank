# Decisões de implementação

Registro das escolhas feitas onde a especificação deixava margem. Em todos os casos foi escolhida a opção mais simples.

## Fase 1: esqueleto

- **Endpoint de saúde:** `GET /health` em cada serviço (controlador próprio, sem Spring Boot Actuator), devolvendo `{"status":"UP","servico":"..."}`. Evita uma dependência fora da stack da Seção 3.4 do artigo. É o endpoint usado pelo healthcheck do Docker Compose.
- **Healthcheck dos serviços Java:** `curl` contra `/health` (a imagem `eclipse-temurin:17-jre` já traz o `curl`). A `loja-demo` só sobe depois que o `recebedor-psp` está saudável, pois depende da API dele.
- **Esquema do banco:** `spring.jpa.hibernate.ddl-auto=update`. Sem ferramenta de migração (Flyway/Liquibase), que não está na stack.
- **Credenciais dos bancos:** `postgres`/`postgres`, configuráveis por `DB_URL`, `DB_USER` e `DB_PASSWORD`. Ambiente apenas didático e local.
- **Tratamento de erros:** as regras de negócio lançam `ResponseStatusException` com o status adequado e um único `@RestControllerAdvice` (`ApiExceptionHandler`) converte para `{"erro": "mensagem"}`. Evita criar uma classe de exceção por tipo de erro.
- **CORS:** configurado apenas no recebedorPSP e no pagadorPSP (os únicos chamados pelo navegador a partir de outra origem, conforme a variável `CORS_ORIGINS` da Seção 9). BancoCentral e lojaDemo servem as próprias telas e não precisam de CORS.
- **Usuário padrão do Spring Security:** desativado (`UserDetailsServiceAutoConfiguration` excluído), já que não há autenticação nesta versão.
