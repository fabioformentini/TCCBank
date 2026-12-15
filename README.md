# TCCBank

Simulador didático do arranjo **Pix**, feito para a disciplina de Desenvolvimento de Aplicações Web Dinâmicas. O projeto reproduz os papéis institucionais do arranjo em três serviços independentes. Há também uma loja virtual de demonstração que integra o pagamento por Pix do mesmo jeito que um aluno faria na própria loja.

> Projeto de TCC: *Simulação de meios de pagamento em e-commerce para fins educacionais: proposta de uma API baseada no protocolo Pix* (Formentini e Oliveira, Ifes Campus Colatina).

O simulador **não** implementa os mecanismos de segurança do arranjo oficial (certificados ICP-Brasil, mTLS, assinatura de mensagens) nem o BR Code EMV real. Também não tem autenticação, devoluções nem Pix agendado. Essas simplificações são deliberadas, para o simulador caber em sala de aula.

## Sumário

1. [Visão geral e arquitetura](#1-visão-geral-e-arquitetura)
2. [Como subir](#2-como-subir)
3. [Endereços das telas](#3-endereços-das-telas)
4. [Ordem de cadastro](#4-ordem-de-cadastro)
5. [Fluxo de pagamento](#5-fluxo-de-pagamento)
6. [Fluxo de rejeição](#6-fluxo-de-rejeição)
7. [Expiração](#7-expiração)
8. [Endpoints por serviço](#8-endpoints-por-serviço)
9. [Exemplos com curl](#9-exemplos-com-curl)
10. [Roteiro de teste manual](#10-roteiro-de-teste-manual)
11. [Variáveis de ambiente](#11-variáveis-de-ambiente)
12. [Demonstração no celular e túnel público](#12-demonstração-no-celular-e-túnel-público)

## 1. Visão geral e arquitetura

| Serviço | Papel no arranjo | Porta | Banco |
|---|---|---|---|
| **recebedorPSP** | PSP do lojista: chaves da loja, cobranças, QR Code, página de pagamento, webhook | 8080 | PostgreSQL `recebedor_db` |
| **pagadorPSP** | PSP do consumidor: contas pagadoras, iniciação e rejeição do pagamento | 8090 | PostgreSQL `pagador_db` |
| **BancoCentral** | Operador do SPI e do DICT: participantes, diretório de chaves, liquidação | 8095 | PostgreSQL `central_db` |
| **lojaDemo** | Loja virtual de exemplo (usa só a API pública do recebedor) | 3000 | H2 em arquivo |

Cada serviço é uma aplicação Spring Boot independente (Java 17, Spring Boot 3.5), com banco próprio (padrão *database per service*). Os serviços se comunicam **somente por REST/JSON**.

```
Loja (lojaDemo) ──POST /cobrancas──────────────► recebedorPSP :8080 ──► recebedor_db
Navegador ──GET /pay/{txid}, GET /cobrancas/{txid} (a cada 2 s)──► recebedorPSP
Navegador ──POST /pagar {txid, contaId}, POST /rejeitar──────────► pagadorPSP :8090 ──► pagador_db
pagadorPSP ──POST /processar-pagamento───────────► BancoCentral :8095 ──► central_db
BancoCentral ──GET /cobrancas/{txid} (validação do txid)──► recebedorPSP
BancoCentral ··POST /webhook/pagamento {txid, status} (assíncrono)··► recebedorPSP
```

Dois modelos de comunicação convivem, como nas integrações reais:

- **Iniciação síncrona.** A página de pagamento chama o pagadorPSP, que chama o BancoCentral e **espera** a resposta da liquidação.
- **Confirmação assíncrona.** Depois de responder ao pagador, o BancoCentral avisa o recebedorPSP por **webhook**, em outra thread e após um atraso configurável (`WEBHOOK_DELAY_MS`, padrão 1,5 s). Até o webhook chegar, a cobrança continua PENDENTE ("aguardando confirmação"). Por isso a página de pagamento e o checkout da loja consultam o status **a cada 2 segundos**.

O retorno síncrono da iniciação **não** é a confirmação do crédito. A loja só deve liberar o pedido quando a cobrança ficar `REALIZADO`.

O BancoCentral não conhece dados comerciais da venda (descrição, produto): ele só vê txid, valor, chaves e ISPBs.

Participantes do SPI criados na inicialização:

| Nome | ISPB | Tipo |
|---|---|---|
| TCCBank Recebedor | `11111111` | BANCO |
| TCCBank Pagador | `22222222` | BANCO |

Cada PSP conhece o próprio ISPB pela variável `PSP_ISPB`.

### Estados

| Entidade | Estados |
|---|---|
| CobrancaPix (recebedor) | `PENDENTE` → `REALIZADO` (pago e confirmado) \| `REJEITADA` (recusada pelo pagador) \| `EXPIRADA` (prazo vencido) |
| Pagamento (pagador) | `PROCESSADA` (aguardando o BancoCentral) → `REALIZADO` \| `REJEITADA` |
| TransacaoLiquidacao (BancoCentral) | `PENDENTE` → `PROCESSADA` (liquidada) \| `REJEITADA` |
| Pedido (loja) | `AGUARDANDO_PAGAMENTO` → `PAGO` \| `RECUSADO` \| `EXPIRADO` |

### Organização do código

Cada serviço segue as mesmas pastas: `controller/`, `service/`, `repository/`, `model/`, `dto/`, `config/` e `client/` (clientes HTTP para os outros serviços). As telas são HTML, CSS e JavaScript puros, em `src/main/resources/static` e `src/main/resources/paginas`. As decisões de implementação estão em [DECISOES.md](DECISOES.md).

## 2. Como subir

Pré-requisito: Docker com o plugin Compose. Não é preciso instalar Java, Maven nem PostgreSQL.

```bash
docker compose up -d --build
```

A primeira execução baixa as imagens e compila os quatro projetos (alguns minutos). Para acompanhar:

```bash
docker compose ps
```

Todos os 7 contêineres devem aparecer como `healthy`. Para ver as mensagens trocadas entre os serviços durante a demonstração (linhas com o prefixo `[SPI]`):

```bash
docker compose logs -f recebedor-psp pagador-psp banco-central loja-demo
```

Para parar, mantendo os dados:

```bash
docker compose down
```

Para parar e **apagar todos os dados** (os dados de demonstração são recriados na próxima subida):

```bash
docker compose down -v
```

### Dados de demonstração

Com `SEED_DEMO=true` (padrão), cada serviço cria seus dados ao subir com o banco vazio:

| Serviço | Dados |
|---|---|
| BancoCentral | Participantes `11111111` (Recebedor) e `22222222` (Pagador) |
| recebedorPSP | Cliente **Loja Demo** (CNPJ 12345678000190), conta 0001/10001 com saldo 0,00 e chave EMAIL `loja@tccbank.dev` registrada no DICT |
| pagadorPSP | **Maria Consumidora** (CPF 12345678909), conta 0001/20001 com saldo 1.000,00 e chave CPF registrada no DICT; **João Sem Saldo** (CPF 98765432100), conta 0001/20002 com saldo 5,00 |

## 3. Endereços das telas

| Tela | Endereço |
|---|---|
| Loja: vitrine | http://localhost:3000/ |
| Loja: checkout "Finalizar pagamento" | http://localhost:3000/checkout/{id} |
| Loja: administração dos pedidos | http://localhost:3000/admin |
| recebedorPSP: administração | http://localhost:8080/admin |
| recebedorPSP: página de pagamento | http://localhost:8080/pay/{txid} |
| pagadorPSP: administração | http://localhost:8090/admin |
| BancoCentral: administração | http://localhost:8095/admin |

As telas administrativas não têm login. As abas de cadastro têm formulário (criar e editar) e botão de excluir. As abas somente leitura se atualizam sozinhas a cada 5 s.

## 4. Ordem de cadastro

Processo da Figura 2 do artigo. Pode ser feito pelas telas `/admin` dos PSPs ou pela API:

1. **Cliente** (`POST /clientes`): nome, registro (CPF/CNPJ, único), e-mail, telefone.
2. **Conta** do cliente (`POST /contas`): agência, número, saldo, tipo (CORRENTE ou POUPANCA) e `clienteId`.
3. **Chave Pix** da conta (`POST /chaves`): tipo (CPF, CNPJ, EMAIL, TELEFONE, EVP), valor e `contaId`. Numa chave EVP com valor vazio, o sistema gera uma chave aleatória.
4. **Registro no DICT**: automático. Antes de salvar a chave, o PSP chama `POST /dict/chaves` no BancoCentral com o próprio ISPB. Se o BancoCentral recusar (chave já registrada → 409; ISPB que não é participante ativo → 422) ou estiver fora do ar (502), **nada é salvo**.

A exclusão segue a ordem inversa: chave (também sai do DICT), depois conta, depois cliente. Excluir um registro que ainda tem dependentes retorna 409 com a explicação.

## 5. Fluxo de pagamento

Processo da Figura 3 do artigo:

1. **Solicitar QR Code.** A loja chama `POST /cobrancas` no recebedorPSP com valor, descrição, chave do lojista e prazo de expiração.
2. **Criar Cobrança Pix.** O recebedor valida a chave (existe, está ativa e é deste PSP), gera um `txid` de 32 caracteres e salva a cobrança como `PENDENTE`.
3. **Criar Transação.** O recebedor chama `POST /transacoes` no BancoCentral. O BancoCentral resolve a chave no DICT, descobre o ISPB recebedor e cria a TransacaoLiquidacao `PENDENTE`. Se essa chamada falhar, a cobrança é desfeita e a loja recebe 502.
4. O recebedor devolve à loja o `txid`, o **payload** ("Pix copia e cola" simplificado), o `payLink` e o `qrCodeUrl`. O QR Code é um PNG cujo conteúdo é a URL da página de pagamento.
5. **Ler QR Code.** O consumidor abre a página de pagamento (`/pay/{txid}`), que mostra o recebedor, o valor, o status e a contagem regressiva, e escolhe uma conta pagadora (lista vinda do pagadorPSP).
6. **Solicitar Dados da Transação.** Ao clicar em **Pagar**, o navegador chama `POST /pagar` no pagadorPSP. O pagador consulta `GET /transacoes/{txid}` no BancoCentral (404 se não existe; 409 se não está pendente).
7. Se o saldo é insuficiente, o pagador grava o Pagamento como `REJEITADA` e responde **422 "Saldo insuficiente"**.
8. **Confirmar Pagamento.** O pagador grava o Pagamento como `PROCESSADA` e chama `POST /processar-pagamento` no BancoCentral, **de forma síncrona**.
9. **Liquidar Pagamentos.** O BancoCentral valida o txid no recebedor (`GET /cobrancas/{txid}`). Se a cobrança está pendente, ele marca a transação como `PROCESSADA`, registra o ISPB pagador e a data, movimenta os saldos das Contas Reservas (pagador −, recebedor +) e responde 200.
10. O pagador debita a conta do consumidor, marca o Pagamento como `REALIZADO` e responde ao navegador: *"Pagamento enviado. Aguardando confirmação."*
11. **Webhook.** Cerca de 1,5 s depois, em outra thread, o BancoCentral envia `POST /webhook/pagamento {txid, status: "REALIZADO"}` ao recebedor. Se falhar, ele tenta mais duas vezes, com 2 s de intervalo.
12. **Registrar Transação.** O recebedor marca a cobrança como `REALIZADO`, credita o valor na conta do lojista e cria a TransacaoPix. O webhook é **idempotente**: repetido, ele não altera nada e só gera o registro "webhook duplicado" na auditoria.
13. **Finalizar Venda.** A página de pagamento (polling de 2 s) mostra "Pagamento confirmado", e o checkout da loja, que também consulta a cada 2 s, mostra "Pedido confirmado".

Cada passo gera uma **MensagemSPI** (o JSON trocado) e um registro de **auditoria**, visíveis nas abas Mensagens e Auditoria das telas administrativas.

## 6. Fluxo de rejeição

Processo da Figura 4 do artigo:

1. Na página de pagamento, o consumidor clica em **Recusar**, e o navegador chama `POST /rejeitar {txid}` no pagadorPSP.
2. O pagador consulta a transação no BancoCentral (404 ou 409, como no pagamento).
3. O pagador chama `POST /rejeitar-pagamento {txid, pagadorISPB, motivo: "RECUSADA_PELO_PAGADOR"}`. O BancoCentral marca a transação como `REJEITADA`.
4. O pagador grava o Pagamento como `REJEITADA` e responde `{txid, status: "REJEITADA"}`.
5. Cerca de 1,5 s depois, o BancoCentral envia o webhook `{txid, status: "REJEITADA"}`, e o recebedor marca a cobrança como `REJEITADA` e cria a TransacaoPix `REJEITADA`.
6. A página mostra "Pagamento recusado", e o checkout da loja mostra a mensagem com o botão **Tentar novamente**, que cria um novo pedido do mesmo produto.

## 7. Expiração

- Toda cobrança tem prazo (`expiracaoSegundos` no pedido; padrão `COBRANCA_EXPIRACAO_PADRAO_S` = 300 s; na loja, `LOJA_EXPIRACAO_S` = 120 s).
- A cada 10 s, uma tarefa agendada do recebedor procura cobranças `PENDENTE` vencidas. A consulta `GET /cobrancas/{txid}` faz a mesma verificação antes de responder.
- Para expirar, o recebedor avisa o BancoCentral (`POST /rejeitar-pagamento` com `motivo: "EXPIRADA"`, **sem** webhook) e marca a cobrança como `EXPIRADA`. Se o BancoCentral disser que a transação já foi liquidada, a cobrança continua pendente à espera do webhook, para não "expirar" um pagamento feito no último segundo.
- Uma cobrança expirada não aceita pagamento: `/pagar` responde **409**.
- Na loja, o pedido vira `EXPIRADO` na próxima consulta, e o checkout mostra "Cobrança expirada".

## 8. Endpoints por serviço

Erros sempre no formato `{"erro": "mensagem"}`: 400 (entrada inválida), 404 (não encontrado), 409 (conflito de estado), 422 (regra de negócio), 502 (falha ao falar com outro serviço).

### recebedorPSP (8080)

| Método e rota | Descrição |
|---|---|
| `GET/POST /clientes`, `GET/PUT/DELETE /clientes/{id}` | CRUD de Cliente |
| `GET/POST /contas`, `GET/PUT/DELETE /contas/{id}` | CRUD de Conta (corpo com `clienteId`) |
| `GET/POST /chaves`, `GET/PUT/DELETE /chaves/{id}` | CRUD de ChavePix (corpo com `contaId`). POST registra no DICT; DELETE remove do DICT; PUT só ativa ou desativa |
| `POST /cobrancas` | Cria cobrança `{valor, descricao, chave, expiracaoSegundos?}` |
| `GET /cobrancas` | Lista cobranças (mais recentes primeiro) |
| `GET /cobrancas/{txid}` | Consulta cobrança (expira se vencida) |
| `GET /cobrancas/{txid}/qrcode` | QR Code PNG 300x300 com a URL da página de pagamento |
| `GET /pay/{txid}` | Página de pagamento |
| `POST /webhook/pagamento` | Webhook do BancoCentral `{txid, status}` (REALIZADO ou REJEITADA) |
| `GET /transacoes`, `GET /mensagens`, `GET /auditoria` | Listagens somente leitura |
| `GET /admin` | Tela de administração |
| `GET /health` | Saúde do serviço |

### pagadorPSP (8090)

| Método e rota | Descrição |
|---|---|
| CRUD `/clientes`, `/contas`, `/chaves` | Igual ao recebedor (chaves registradas no DICT com o ISPB do pagador) |
| `POST /pagar` | Inicia pagamento `{txid, contaId}` |
| `POST /rejeitar` | Recusa a cobrança `{txid}` |
| `GET /pagamentos`, `GET /mensagens`, `GET /auditoria` | Listagens somente leitura |
| `GET /admin` | Tela de administração |
| `GET /health` | Saúde do serviço |

### BancoCentral (8095)

| Método e rota | Descrição |
|---|---|
| `GET/POST /participantes`, `GET/PUT/DELETE /participantes/{id}` | Participantes do SPI |
| `POST /dict/chaves` | Registra chave `{tipo, valor, contaBanco, agencia, ispb}` (409 duplicada; 422 ISPB não participante ativo) |
| `GET /dict/chaves`, `GET /dict/chaves/{valor}`, `DELETE /dict/chaves/{valor}` | Consulta e remoção de chaves |
| `POST /transacoes` | Cria transação `{txid, valor, chaveDestino}` resolvendo a chave no DICT |
| `GET /transacoes`, `GET /transacoes/{txid}` | Consulta transações `{txid, valor, status, recebedorISPB, recebedorNome, ...}` |
| `POST /processar-pagamento` | Liquidação `{txid, pagadorISPB}` + webhook assíncrono |
| `POST /rejeitar-pagamento` | Rejeição `{txid, pagadorISPB?, motivo}` (webhook se o motivo não for EXPIRADA) |
| `GET /mensagens`, `GET /auditoria` | Listagens somente leitura |
| `GET /admin` | Tela de administração |
| `GET /health` | Saúde do serviço |

### lojaDemo (3000)

| Método e rota | Descrição |
|---|---|
| `GET /` | Vitrine com 3 produtos |
| `POST /api/pedidos` | Cria pedido `{produtoId}` e a cobrança no recebedor |
| `GET /api/pedidos`, `GET /api/pedidos/{id}` | Consulta (sincroniza com o status da cobrança) |
| `GET /checkout/{id}` | Página "Finalizar pagamento" |
| `GET /admin` | Administração dos pedidos |
| `GET /health` | Saúde do serviço |

## 9. Exemplos com curl

Os exemplos usam os dados de demonstração.

**Cadastro (Figura 2)**

```bash
# 1. Cliente
curl -s -X POST localhost:8080/clientes -H 'Content-Type: application/json' \
  -d '{"nome":"Padaria do Zé","registro":"11222333000144","email":"ze@padaria.dev","telefone":"(27) 99999-9999"}'

# 2. Conta (use o "id" devolvido acima)
curl -s -X POST localhost:8080/contas -H 'Content-Type: application/json' \
  -d '{"numero":"10002","agencia":"0001","saldo":0,"tipo":"CORRENTE","clienteId":"<ID_DO_CLIENTE>"}'

# 3. Chave Pix (registrada no DICT automaticamente)
curl -s -X POST localhost:8080/chaves -H 'Content-Type: application/json' \
  -d '{"tipo":"EMAIL","valor":"ze@padaria.dev","contaId":"<ID_DA_CONTA>"}'

# 4. Conferir no DICT
curl -s localhost:8095/dict/chaves/ze@padaria.dev
```

**Pagamento (Figura 3)**

```bash
# Cobrança de 50,00 para a loja
curl -s -X POST localhost:8080/cobrancas -H 'Content-Type: application/json' \
  -d '{"valor":50.00,"descricao":"Pedido 12","chave":"loja@tccbank.dev","expiracaoSegundos":120}'

# Conta da Maria no pagador
curl -s localhost:8090/contas

# Pagar (iniciação síncrona)
curl -s -X POST localhost:8090/pagar -H 'Content-Type: application/json' \
  -d '{"txid":"<TXID>","contaId":"<ID_DA_CONTA_DA_MARIA>"}'

# Logo depois: PENDENTE. Cerca de 1,5 s depois: REALIZADO (webhook)
curl -s localhost:8080/cobrancas/<TXID>

# Liquidação no BancoCentral
curl -s localhost:8095/transacoes/<TXID>
```

**Rejeição (Figura 4)**

```bash
curl -s -X POST localhost:8090/rejeitar -H 'Content-Type: application/json' -d '{"txid":"<TXID>"}'
```

**Webhook repetido (idempotência)**

```bash
curl -s -X POST localhost:8080/webhook/pagamento -H 'Content-Type: application/json' \
  -d '{"txid":"<TXID>","status":"REALIZADO"}'
```

**Loja**

```bash
curl -s -X POST localhost:3000/api/pedidos -H 'Content-Type: application/json' -d '{"produtoId":1}'
curl -s localhost:3000/api/pedidos
```

## 10. Roteiro de teste manual

Comece do zero: `docker compose down -v` e depois `docker compose up -d --build`. Espere os 7 contêineres ficarem `healthy`.

### Cadastro e DICT

1. Abra http://localhost:8095/admin, aba **DICT**: aparecem as chaves `loja@tccbank.dev` (ISPB 11111111) e o CPF da Maria (ISPB 22222222).
2. Em http://localhost:8080/admin, cadastre um **Cliente**, depois uma **Conta** para ele e uma **Chave Pix** EMAIL para a conta. Volte à aba DICT do BancoCentral: a nova chave aparece com o ISPB 11111111.
3. Tente cadastrar uma chave com o valor `12345678909` (CPF da Maria, já registrado pelo pagador). Aparece o erro "já registrada no DICT" (409) e nada é salvo.
4. Exclua a chave criada no passo 2. Ela some da aba DICT do BancoCentral.

### Pagamento, liquidação e webhook

1. Crie uma cobrança de 50,00 (curl da seção 9) e abra o `payLink` no navegador.
2. Escolha **Maria Consumidora** e clique em **Pagar**. A página mostra "Pagamento enviado. Aguardando confirmação." com status PENDENTE e, cerca de 1,5 s depois, **"Pagamento confirmado"** (REALIZADO).
3. Confira os saldos: Maria com 950,00 (http://localhost:8090/admin, Contas) e Loja Demo com 50,00 (http://localhost:8080/admin, Contas).
4. BancoCentral, aba Liquidações: a transação está PROCESSADA, com pagador 22222222. recebedorPSP, aba Transações: TransacaoPix REALIZADO.
5. Reenvie o mesmo webhook (curl da seção 9): a resposta é 200, o saldo da loja continua 50,00 e a auditoria do recebedor registra "WEBHOOK_DUPLICADO".

### Rejeição, expiração e erros

1. Crie uma cobrança, abra a página de pagamento e clique em **Recusar**. Cerca de 1,5 s depois a página mostra **"Pagamento recusado"** (REJEITADA).
2. Crie uma cobrança com `"expiracaoSegundos": 30` e não pague. Em até 40 s ela fica EXPIRADA sozinha (recebedorPSP, aba Cobranças). Tentar pagá-la (`POST /pagar`) retorna **409**.
3. Crie uma cobrança e tente pagar com **João Sem Saldo**: a página mostra "Saldo insuficiente" (422).
4. `curl -i localhost:8080/cobrancas/naoexiste` retorna 404. `POST /pagar` com `"txid":"naoexiste"` também retorna 404.

### Loja de demonstração

1. Em http://localhost:3000, clique em **Comprar** em um produto. O checkout mostra o QR Code, o "Pix copia e cola", a contagem regressiva e o botão **Abrir página de pagamento**.
2. Abra a página de pagamento (nova aba) e pague com a Maria. Sem recarregar, o checkout muda para **"Pedido confirmado"**.
3. Compre outro produto e não pague. Depois de 120 s (`LOJA_EXPIRACAO_S`), o pedido aparece como **EXPIRADO** em http://localhost:3000/admin e o checkout mostra "Cobrança expirada" com o botão **Tentar novamente**.
4. Compre de novo, recuse na página de pagamento e confira que o pedido fica **RECUSADO**.

## 11. Variáveis de ambiente

Nenhum endereço de outro serviço é fixo no código. O navegador acessa os serviços por `localhost`, e os serviços se acessam pelos nomes do Compose. Por isso as variáveis `*_PUBLIC_URL` (endereço visto pelo navegador) são separadas das `*_BASEURL` (endereço visto pelos serviços).

| Variável | Onde | Padrão |
|---|---|---|
| `CENTRAL_BASEURL` | recebedor, pagador | `http://banco-central:8095` |
| `RECEBEDOR_BASEURL` | BancoCentral, loja | `http://recebedor-psp:8080` |
| `PUBLIC_BASE_URL` | recebedor (links e QR Code) | `http://localhost:8080` |
| `PAGADOR_PUBLIC_URL` | recebedor (injetado na página de pagamento) | `http://localhost:8090` |
| `RECEBEDOR_PUBLIC_URL` | loja (links e QR no navegador) | `http://localhost:8080` |
| `PSP_ISPB` | recebedor / pagador | `11111111` / `22222222` |
| `WEBHOOK_DELAY_MS` | BancoCentral | `1500` |
| `COBRANCA_EXPIRACAO_PADRAO_S` | recebedor | `300` |
| `LOJA_CHAVE_PIX` | loja | `loja@tccbank.dev` |
| `LOJA_EXPIRACAO_S` | loja | `120` |
| `SEED_DEMO` | todos | `true` |
| `CORS_ORIGINS` | recebedor, pagador | `http://localhost:8080,http://localhost:3000` |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | todos | bancos do Compose (`postgres`/`postgres`) |
| `TZ` | todos | `America/Sao_Paulo` |

## 12. Demonstração no celular e túnel público

Por padrão, a página de pagamento e o QR Code apontam para `localhost`, que só funciona no próprio computador. Para ler o QR Code com o celular, o celular precisa alcançar o **recebedorPSP** (página de pagamento) e o **pagadorPSP** (o navegador do celular chama `/contas` e `/pagar` diretamente). Basta trocar três variáveis num arquivo `.env` na raiz do projeto, ao lado do `docker-compose.yml`. O Compose lê esse arquivo sozinho, e o `.env` não é versionado.

### Opção A: celular na mesma rede Wi-Fi (sem internet)

1. Descubra o IP do computador na rede (Linux: `hostname -I`; Windows: `ipconfig`), por exemplo `192.168.0.10`.
2. Crie o `.env`:

   ```
   PUBLIC_BASE_URL=http://192.168.0.10:8080
   PAGADOR_PUBLIC_URL=http://192.168.0.10:8090
   CORS_ORIGINS=http://192.168.0.10:8080,http://localhost:8080,http://localhost:3000
   ```

3. Recrie os contêineres com `docker compose up -d`. Se o firewall bloquear as portas 8080 e 8090, libere-as.
4. Compre na loja pelo computador (http://localhost:3000) e leia o QR Code do checkout com a câmera do celular. O QR leva a `http://192.168.0.10:8080/pay/{txid}`. Pague pelo celular e veja o checkout no computador mudar para "Pedido confirmado".

### Opção B: túnel público com ngrok

Para redes que isolam os aparelhos (comum em Wi-Fi institucional), exponha o recebedor e o pagador por túneis HTTP públicos. Com o [ngrok](https://ngrok.com) instalado e autenticado, crie um arquivo `ngrok.yml` (fora do repositório):

```yaml
version: "2"
tunnels:
  recebedor:
    proto: http
    addr: 8080
  pagador:
    proto: http
    addr: 8090
```

Rode `ngrok start --all --config ~/.config/ngrok/ngrok.yml --config ngrok.yml`. Anote os dois endereços `https://...ngrok-free.app` e preencha o `.env`:

```
PUBLIC_BASE_URL=https://<endereco-do-recebedor>.ngrok-free.app
PAGADOR_PUBLIC_URL=https://<endereco-do-pagador>.ngrok-free.app
CORS_ORIGINS=https://<endereco-do-recebedor>.ngrok-free.app,http://localhost:8080,http://localhost:3000
```

Depois, `docker compose up -d`. Na primeira visita pelo celular, o ngrok pode mostrar uma página de aviso: toque em **Visit Site**. As chamadas da página ao pagador já enviam o cabeçalho `ngrok-skip-browser-warning`, para que o aviso não atrapalhe.

### Expor o BancoCentral

Os PSPs encontram o BancoCentral pela variável `CENTRAL_BASEURL`. Para que PSPs rodando em outra máquina (por exemplo, um PSP escrito pelos alunos) usem o mesmo operador, exponha a porta 8095 com `ngrok http 8095` e configure, nesses PSPs, `CENTRAL_BASEURL=https://<endereco-do-bancocentral>.ngrok-free.app`. Para que o webhook chegue, o BancoCentral também precisa alcançar o recebedor: ajuste `RECEBEDOR_BASEURL` se o recebedor não estiver no mesmo Compose.
