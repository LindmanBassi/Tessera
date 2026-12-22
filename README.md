# Tessera

[![CI](https://github.com/LindmanBassi/Tessera/actions/workflows/ci.yml/badge.svg)](https://github.com/LindmanBassi/Tessera/actions/workflows/ci.yml)

Plataforma de venda de ingressos em microsserviços (Java 21 + Spring Boot 4).

O problema central é não vender mais ingressos do que existem quando muita gente
tenta comprar o mesmo lote ao mesmo tempo. O projeto implementa quatro estratégias
de controle de estoque e testa cada uma com compras concorrentes contra um Postgres real.
O pagamento é processado por outro serviço, de forma assíncrona, com uma saga sobre RabbitMQ.

## Serviços

| Serviço | Responsabilidade | Banco |
|---|---|---|
| `ticket-service` | eventos, lotes, estoque e pedidos (API REST) | Postgres `ticket` |
| `payment-service` | processa o pagamento de cada pedido criado | Postgres `pagamento` |

Cada serviço tem o próprio banco. Eles só conversam por mensagens no RabbitMQ.

## Estratégias de estoque

Cenário dos testes: um lote com 10 ingressos e 50 compradores disparando a compra no mesmo instante.

| Estratégia | Como funciona | Vendidos | Observado no teste |
|---|---|---|---|
| Ingênua | lê o estoque, confere em memória e grava o novo valor | 50 | overselling; o estoque ainda sobra entre 3 e 6 por causa de lost update |
| Lock pessimista | `SELECT ... FOR NO KEY UPDATE` trava a linha do lote até o fim da transação | 10 | 50 SELECTs com lock, as compras entram em fila |
| Lock otimista | `@Version` no lote e nova tentativa com `@Retryable` quando a versão muda | 10 | cerca de 70 conflitos de versão resolvidos com retry |
| Update atômico | `UPDATE lotes SET quantidade_disponivel = quantidade_disponivel - :n WHERE id = :id AND quantidade_disponivel >= :n` | 10 | 50 UPDATEs, 40 retornam 0 linhas |

A estratégia é escolhida pela propriedade `tessera.estoque.estrategia`
(`ingenua`, `pessimista`, `otimista` ou `atomico`). O padrão é `atomico`.

A ingênua existe só para mostrar o problema. Entre as outras, o update atômico é a mais simples
e faz uma query por compra; o lock pessimista serve quando é preciso ler e validar mais coisas
antes de gravar; o otimista funciona bem com pouca disputa, mas com muita gente no mesmo lote
gasta várias tentativas.

## Saga de pagamento

A compra responde na hora com o pedido `AGUARDANDO_PAGAMENTO`. O pagamento acontece depois,
no `payment-service`, e o pedido é confirmado ou cancelado quando a resposta volta.

```mermaid
sequenceDiagram
    participant C as Cliente
    participant T as ticket-service
    participant R as RabbitMQ
    participant P as payment-service

    C->>T: POST /api/pedidos
    T->>T: baixa o estoque e salva o pedido (AGUARDANDO_PAGAMENTO)
    T-->>C: 201 Created
    T->>R: pedido.criado (depois do commit)
    R->>P: pedido.criado
    P->>P: salva o pagamento (aprova até R$ 1000, recusa acima)
    P->>R: pagamento.aprovado ou pagamento.recusado
    R->>T: resultado do pagamento
    alt aprovado
        T->>T: pedido CONFIRMADO
    else recusado
        T->>T: pedido CANCELADO e estoque devolvido
    end
```

| Exchange (topic) | Rota | Fila | Consumidor |
|---|---|---|---|
| `tessera.pedidos` | `pedido.criado` | `payment-service.pedido-criado` | payment-service |
| `tessera.pagamentos` | `pagamento.*` | `ticket-service.pagamento-processado` | ticket-service |

### Falhas tratadas

- **Mensagem duplicada.** O RabbitMQ entrega pelo menos uma vez, então os consumidores são idempotentes:
  o pagamento é único por pedido (`UNIQUE (pedido_id)`) e confirmar ou cancelar um pedido que já está
  nesse status não faz nada. O pedido é lido com `SELECT ... FOR UPDATE`, então duas mensagens iguais
  em paralelo não devolvem o estoque duas vezes.
- **Erro passageiro.** O listener tenta de novo 3 vezes com backoff (500ms, 1s, 2s).
- **Erro permanente.** JSON inválido ou regra de negócio violada (ex.: recusa de um pedido já confirmado)
  não passa pelo retry e vai direto para a DLQ da fila (`*.dlq`).
- **Publicação perdida.** O `pedido.criado` só é publicado depois do commit, então nunca sai mensagem de
  um pedido que sofreu rollback. Se o RabbitMQ estiver fora do ar nesse momento, o pedido fica sem
  resposta; uma rotina agendada cancela pedidos que passam de 15 minutos aguardando pagamento e devolve
  o estoque. A garantia completa de entrega (outbox) está no roadmap.
- **Aprovação depois da expiração.** Se o pagamento for aprovado depois que o pedido já expirou, a
  confirmação é recusada e a mensagem vai para a DLQ. O estorno automático desse caso ainda não existe.

## Idempotência

`POST /api/pedidos` exige o header `Idempotency-Key` (UUID). Se o cliente repetir a requisição
com a mesma chave (timeout, clique duplo, retry do app), a API devolve o mesmo pedido em vez de
criar outro e baixar o estoque de novo. A chave é salva na mesma transação do pedido, com
constraint `UNIQUE`, e vale por 24h. Uma rotina agendada apaga as chaves vencidas.

Reusar a chave com outro lote ou outra quantidade retorna `422`.

## Endpoints (ticket-service)

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/eventos` | cria um evento |
| GET | `/api/eventos/{id}` | busca o evento com seus lotes |
| POST | `/api/eventos/{id}/lotes` | cria um lote no evento |
| POST | `/api/pedidos` | compra ingressos (de 1 a 6 por pedido) |
| GET | `/api/pedidos/{id}` | busca um pedido e o status do pagamento |

Erros seguem o formato Problem Details (RFC 9457). A documentação completa fica no Swagger:
`http://localhost:8080/swagger-ui/index.html`.

Exemplo de fluxo:

```http
POST /api/eventos
{ "nome": "Show de Rock", "local": "Allianz Parque", "iniciaEm": "2027-03-20T22:00:00Z" }

POST /api/eventos/{eventoId}/lotes
{ "nome": "1º lote", "preco": 120.00, "quantidade": 100 }

POST /api/pedidos
Idempotency-Key: 0f8c6b1e-2d4a-4c1b-9a7e-5b3d2c1a0f9e
{ "loteId": "{loteId}", "quantidade": 2 }

GET /api/pedidos/{pedidoId}
→ "status": "CONFIRMADO"
```

## Como rodar

Pré-requisitos: Java 21 e Docker.

```bash
docker compose up -d
```

Em um terminal:

```bash
cd services/ticket-service
./mvnw spring-boot:run
```

Em outro:

```bash
cd services/payment-service
./mvnw spring-boot:run
```

| O quê | Endereço |
|---|---|
| ticket-service | `http://localhost:8080` |
| payment-service | `http://localhost:8082` |
| Painel do RabbitMQ | `http://localhost:15672` (usuário e senha `tessera`) |

Para subir um serviço sozinho, sem o docker compose, `./mvnw spring-boot:test-run` cria
Postgres e RabbitMQ com Testcontainers. Nesse modo cada serviço tem o próprio RabbitMQ,
então eles não conversam entre si.

Testes (unitários, integração e concorrência), em cada serviço:

```bash
./mvnw verify
```

## Stack

Java 21, Spring Boot 4, Spring Data JPA, PostgreSQL 18, Flyway, RabbitMQ (Spring AMQP),
Bean Validation, springdoc-openapi, JUnit 5, Mockito, Awaitility, Testcontainers e GitHub Actions.

## Roadmap

- [x] v0.1 Núcleo de concorrência (Postgres, Flyway, idempotência, Testcontainers, CI, OpenAPI)
- [x] v0.2 Saga de pagamento com RabbitMQ (payment-service, retry, DLQ, expiração de pedidos)
- [ ] v0.3 Notificações, QR code e check-in
- [ ] v1.0 Redis, assentos, gateway com JWT, outbox
