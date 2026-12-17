# Tessera

[![CI](https://github.com/LindmanBassi/Tessera/actions/workflows/ci.yml/badge.svg)](https://github.com/LindmanBassi/Tessera/actions/workflows/ci.yml)

Plataforma de venda de ingressos em microsserviços (Java 21 + Spring Boot 4).

O problema central é não vender mais ingressos do que existem quando muita gente
tenta comprar o mesmo lote ao mesmo tempo. O projeto implementa quatro estratégias
de controle de estoque e testa cada uma com compras concorrentes contra um Postgres real.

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

## Idempotência

`POST /api/pedidos` exige o header `Idempotency-Key` (UUID). Se o cliente repetir a requisição
com a mesma chave (timeout, clique duplo, retry do app), a API devolve o mesmo pedido em vez de
criar outro e baixar o estoque de novo. A chave é salva na mesma transação do pedido, com
constraint `UNIQUE`, e vale por 24h. Uma rotina agendada apaga as chaves vencidas.

Reusar a chave com outro lote ou outra quantidade retorna `422`.

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/eventos` | cria um evento |
| GET | `/api/eventos/{id}` | busca o evento com seus lotes |
| POST | `/api/eventos/{id}/lotes` | cria um lote no evento |
| POST | `/api/pedidos` | compra ingressos (de 1 a 6 por pedido) |
| GET | `/api/pedidos/{id}` | busca um pedido |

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
```

## Como rodar

Pré-requisitos: Java 21 e Docker.

```bash
docker compose up -d
cd services/ticket-service
./mvnw spring-boot:run
```

Para rodar sem o docker compose, usando um Postgres do Testcontainers:

```bash
cd services/ticket-service
./mvnw spring-boot:test-run
```

Testes (unitários, integração e concorrência):

```bash
cd services/ticket-service
./mvnw verify
```

## Stack

Java 21, Spring Boot 4, Spring Data JPA, PostgreSQL 18, Flyway, Bean Validation,
springdoc-openapi, JUnit 5, Mockito, Testcontainers e GitHub Actions.

## Roadmap

- [x] v0.1 Núcleo de concorrência (Postgres, Flyway, idempotência, Testcontainers, CI, OpenAPI)
- [ ] v0.2 Saga de pagamento com RabbitMQ
- [ ] v0.3 Notificações, QR code e check-in
- [ ] v1.0 Redis, assentos, gateway com JWT, outbox
