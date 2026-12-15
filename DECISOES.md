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

## Fase 3: cobrança, pagamento, liquidação e webhook

- **txid:** UUID aleatório sem hífens (32 caracteres hexadecimais, portanto alfanuméricos e únicos).
- **Página de pagamento:** HTML em `src/main/resources/paginas/pay.html`, servido por `GET /pay/{txid}` com o marcador `__PAGADOR_PUBLIC_URL__` substituído pelo valor da variável. Não se usou motor de templates (fora da stack). CSS e JS ficam em `static/`.
- **Fuso horário:** os serviços rodam com `TZ=America/Sao_Paulo` no Compose. As datas são `LocalDateTime` (sem fuso) e a contagem regressiva no navegador interpreta `expiracao` como hora local; com o mesmo fuso no servidor e no navegador, a contagem fica correta na apresentação.
- **chaveDestino do Pagamento:** a resposta de `GET /transacoes/{txid}` do BancoCentral não traz a chave (a TransacaoLiquidacao da Figura 6 não tem esse atributo). A página de pagamento envia `chaveDestino` como campo opcional em `POST /pagar` e `POST /rejeitar`, lido da cobrança (como o app do banco faria ao ler o QR Code). A descrição do Pagamento é montada com o nome e o ISPB do recebedor fornecidos pelo BancoCentral, pois o pagador não conhece a descrição comercial.
- **Resposta de `GET /transacoes` no BancoCentral:** além de `{txid, valor, status, recebedorISPB, recebedorNome}`, inclui `pagadorISPB`, `dataCriacao` e `dataLiquidacao` (usados pela aba Liquidações). Os ISPBs são devolvidos como código, não como objeto.
- **Falha ao criar a transação no BancoCentral:** a cobrança é apagada e a resposta é sempre 502, com a mensagem do BancoCentral, conforme a seção 6.1.
- **Concorrência:** o webhook no recebedor e a liquidação/rejeição no BancoCentral leem a linha com bloqueio (`PESSIMISTIC_WRITE`), e os saldos das Contas Reservas são ajustados com um `UPDATE` atômico. Assim, webhooks repetidos ou cliques duplos não creditam nem liquidam duas vezes.
- **Ordem na liquidação:** o BancoCentral consulta o recebedor (`GET /cobrancas/{txid}`) antes de bloquear a transação, para que uma expiração disparada por essa consulta (Fase 4) possa atualizar a mesma transação sem travamento.
- **Mensagem da criação da transação no BancoCentral:** registrada com o tipo COBRANCA.
- **Ordem da listagem de pagamentos:** a entidade Pagamento (Figura 5) não tem data; a listagem inverte a ordem de inserção para mostrar os mais recentes primeiro.
- **Retentativa do webhook (P1):** implementada já nesta fase, por ser pequena: até 3 tentativas com 2 s de intervalo; cada resultado gera MensagemSPI WEBHOOK (PROCESSADA ou REJEITADA) e auditoria.

## Fase 4: rejeição, expiração e erros

- **Expiração coordenada com o BancoCentral:** o recebedor avisa o BancoCentral (`POST /rejeitar-pagamento`, motivo EXPIRADA) **antes** de marcar a cobrança como EXPIRADA. Se o BancoCentral responder 409 (a transação já foi liquidada ou recusada), a cobrança continua PENDENTE e o webhook decide o estado final; isso evita marcar como expirada uma cobrança que foi paga segundos antes do vencimento. Se o BancoCentral estiver fora do ar ou não tiver a transação, a cobrança expira localmente mesmo assim (o fato fica no log e numa MensagemSPI REJEITADA).
- **Mesma rotina nos dois caminhos:** o scheduler (a cada 10 s) e a consulta `GET /cobrancas/{txid}` usam o mesmo método `ExpiracaoService.expirar`.
- **Corpo de `POST /rejeitar`:** `{txid}` obrigatório; `contaId` e `chaveDestino` opcionais. O Pagamento REJEITADA é gravado depois que o BancoCentral aceita a rejeição.
- **Pagamento de cobrança vencida ainda não expirada:** a validação do txid pelo BancoCentral consulta o recebedor, que expira a cobrança nessa consulta; o BancoCentral recebe EXPIRADA, marca a transação REJEITADA e responde 409, e o pagador grava o Pagamento como REJEITADA sem debitar a conta.

## Fase 5: loja de demonstração

- **Catálogo sem endpoint:** os 3 produtos fixos são injetados como JSON nas páginas `/` e `/checkout/{id}` (marcador `__PRODUTOS__`), evitando criar uma rota `/api/produtos` que não está na especificação. "Tentar novamente" encontra o produto pelo nome do pedido nesse catálogo.
- **Dados da cobrança no checkout:** `GET /api/pedidos/{id}` sempre consulta a cobrança no recebedor (já necessário para sincronizar o status) e devolve `payload` e `expiracao` junto com o pedido; `payLink` e `qrCodeUrl` são montados com `RECEBEDOR_PUBLIC_URL` (endereço visto pelo navegador). A listagem do admin não traz esses campos.
- **Falha ao criar a cobrança:** o pedido recém-criado é apagado e a loja responde 502 com a mensagem do recebedor.
- **Falha do recebedor na sincronização:** a consulta de pedidos responde 502 (o erro aparece no aviso da tela), em vez de esconder a falha.
- **Descrição enviada ao recebedor:** `Pedido {id} - {produto}`.
- **CSS:** regra `[hidden] { display: none !important; }` no `app.css`, porque `button`/`.botao` com `display: inline-block` anulavam o atributo `hidden`.

## Fase 6: telas administrativas

- **Auxiliares de tela:** `admin.js` (cópia idêntica nos três serviços) contém só funções pequenas de apoio (abas, aviso, ler/preencher formulário, salvar/excluir). Cada aba é escrita explicitamente no HTML da tela, sem componente genérico de CRUD. As abas de cadastro dos PSPs (Clientes, Contas, Chaves Pix) estão em `cadastro.js`, idêntico no recebedor e no pagador.
- **Rota `/admin`:** cada serviço serve `paginas/admin.html` por um controlador, como a página de pagamento.
- **DICT na tela do BancoCentral:** somente leitura. As chaves são registradas e removidas pelos PSPs (Figura 2), então a tela do operador não cria nem exclui chaves.
- **Edição de chave Pix na tela:** os campos conta, tipo e valor ficam bloqueados; só "Ativa" pode ser alterado (mesma regra da API).

## Fase 7: mensagens, auditoria, retentativa e README

- **Cobertura de MensagemSPI:** recebedor grava COBRANCA, WEBHOOK, REJEICAO (expiração) e DICT; pagador grava PAGAMENTO, REJEICAO e DICT; BancoCentral grava COBRANCA (criação da transação), LIQUIDACAO, REJEICAO e WEBHOOK. Recusas locais que não chegam a ser enviadas a outro participante (ex.: saldo insuficiente) geram só auditoria.
- **Falha definitiva do webhook:** depois das 3 tentativas, o BancoCentral grava MensagemSPI WEBHOOK com status REJEITADA e o evento `WEBHOOK_FALHOU` na auditoria. A cobrança continua PENDENTE no recebedor (divergência de estado entre participantes, visível nas telas, como descrito no artigo), e a tarefa de expiração não a expira, porque o BancoCentral informa que a transação já foi liquidada.

## Fase 8: demonstração no celular

- **Sobrescrita por `.env`:** no `docker-compose.yml`, as variáveis da tabela da seção 9 da especificação usam `${VARIAVEL:-padrão}`, para que a demonstração no celular só exija um arquivo `.env` (não versionado), sem editar o compose. `PSP_ISPB` e `DB_URL` continuam fixos por serviço.
- **Duas opções documentadas:** mesma rede Wi-Fi (IP do computador, sem internet, mais simples) e túnel ngrok (para redes que isolam os aparelhos). A opção da rede local foi verificada abrindo a página pelo IP e pagando com origem cruzada. O túnel ngrok **não** foi testado, por exigir conta no serviço.
- **Cabeçalho `ngrok-skip-browser-warning`:** enviado por `api()` em todas as chamadas JSON das telas. Sem ele, o ngrok gratuito devolve uma página HTML de aviso às chamadas `fetch` da página de pagamento ao pagador. Fora do ngrok, o cabeçalho é ignorado.
