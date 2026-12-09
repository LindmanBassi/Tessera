# Tessera
Plataforma de venda de ingressos em microsserviços (Java + Spring Boot),
focada em evitar overselling sob alta concorrência.

## Roadmap
- v0.1 Núcleo de concorrência (Postgres, Flyway, idempotência, Testcontainers, CI)
- v0.2 Saga de pagamento com RabbitMQ
- v0.3 Notificações, QR code e check-in
- v1.0 Redis, assentos, gateway com JWT, outbox
