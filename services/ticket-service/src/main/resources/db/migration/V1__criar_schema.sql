CREATE TABLE eventos (
    id        UUID         NOT NULL,
    nome      VARCHAR(200) NOT NULL,
    local     VARCHAR(200) NOT NULL,
    inicia_em TIMESTAMPTZ  NOT NULL,
    CONSTRAINT pk_eventos PRIMARY KEY (id)
);

CREATE TABLE lotes (
    id                    UUID           NOT NULL,
    evento_id             UUID           NOT NULL,
    nome                  VARCHAR(100)   NOT NULL,
    preco                 DECIMAL(19, 2) NOT NULL,
    quantidade_total      INTEGER        NOT NULL,
    quantidade_disponivel INTEGER        NOT NULL,
    CONSTRAINT pk_lotes PRIMARY KEY (id),
    CONSTRAINT fk_lotes_evento FOREIGN KEY (evento_id) REFERENCES eventos (id),
    CONSTRAINT ck_lotes_preco CHECK (preco >= 0),
    CONSTRAINT ck_lotes_quantidade_total CHECK (quantidade_total > 0),
    CONSTRAINT ck_lotes_quantidade_disponivel CHECK (quantidade_disponivel BETWEEN 0 AND quantidade_total)
);

CREATE INDEX idx_lotes_evento ON lotes (evento_id);

CREATE TABLE pedidos (
    id         UUID        NOT NULL,
    lote_id    UUID        NOT NULL,
    quantidade INTEGER     NOT NULL,
    criado_em  TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_pedidos PRIMARY KEY (id),
    CONSTRAINT fk_pedidos_lote FOREIGN KEY (lote_id) REFERENCES lotes (id),
    CONSTRAINT ck_pedidos_quantidade CHECK (quantidade > 0)
);

CREATE INDEX idx_pedidos_lote ON pedidos (lote_id);
