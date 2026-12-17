CREATE TABLE chaves_idempotencia (
    id        UUID        NOT NULL,
    chave     UUID        NOT NULL,
    pedido_id UUID        NOT NULL,
    criado_em TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_chaves_idempotencia PRIMARY KEY (id),
    CONSTRAINT uk_chaves_idempotencia_chave UNIQUE (chave),
    CONSTRAINT uk_chaves_idempotencia_pedido UNIQUE (pedido_id),
    CONSTRAINT fk_chaves_idempotencia_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos (id)
);

CREATE INDEX idx_chaves_idempotencia_criado_em ON chaves_idempotencia (criado_em);
