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

## Fase 2: cadastro e DICT

- **Respostas da API:** os controladores devolvem as próprias entidades JPA (sem DTO de saída). Conta traz o Cliente aninhado e ChavePix traz a Conta, o que já fornece aos selects das telas o nome do cliente.
- **Alteração de ChavePix (PUT):** só o campo `ativa` pode mudar. Tipo, valor e conta fazem parte do registro no DICT, e o DICT não tem rota de alteração na especificação. Para mudá-los, exclui-se a chave e cadastra-se outra. O DICT não é avisado da desativação: a validação de chave ativa acontece no recebedor, ao criar a cobrança.
- **Alteração de Conta:** número e agência não podem mudar enquanto a conta tiver chaves Pix (são os dados `contaBanco` e `agencia` registrados no DICT). Retorna 409.
- **Exclusões com dependentes:** Cliente com contas, Conta com chaves e Participante com chaves no DICT retornam 409 com mensagem explicativa, em vez de erro de chave estrangeira.
- **Exclusão de chave que não está no DICT:** se o BancoCentral responder 404, a chave é removida só do PSP e o fato é registrado em log (WARN).
- **Validação do valor da chave:** apenas obrigatório (exceto EVP vazio, que gera UUID). Não há validação de formato de CPF, CNPJ, e-mail ou telefone.
- **Auditoria do DICT:** são auditados registro, remoção, consulta por valor (`GET /dict/chaves/{valor}`) e as recusas. A listagem completa (`GET /dict/chaves`) não gera auditoria, pois a tela administrativa a consulta a cada 5 s e encheria a trilha.
- **Saldo inicial da Conta Reservas:** 1.000.000,00 para os dois participantes do seed (a especificação não define o valor).
- **Seed dos PSPs:** antes de registrar chaves, espera até 10 × 3 s o BancoCentral responder `GET /participantes` contendo o próprio ISPB (e não só estar no ar), para não haver corrida com o seed dos participantes. Registros fictícios: Loja Demo CNPJ `12345678000190`, conta `0001/10001`; Maria CPF `12345678909`, conta `0001/20001`; João CPF `98765432100`, conta `0001/20002`.
- **Mensagens SPI do tipo DICT:** cada registro ou remoção de chave grava uma MensagemSPI (tipo DICT), com statusEnvio PROCESSADA ou REJEITADA conforme a resposta do BancoCentral.
