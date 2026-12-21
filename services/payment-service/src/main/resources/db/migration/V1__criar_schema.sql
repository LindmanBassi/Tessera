CREATE TABLE pagamentos (
    id        UUID           NOT NULL,
    pedido_id UUID           NOT NULL,
    valor     DECIMAL(19, 2) NOT NULL,
    status    VARCHAR(10)    NOT NULL,
    criado_em TIMESTAMPTZ    NOT NULL,
    CONSTRAINT pk_pagamentos PRIMARY KEY (id),
    CONSTRAINT uk_pagamentos_pedido UNIQUE (pedido_id),
    CONSTRAINT ck_pagamentos_valor CHECK (valor >= 0),
    CONSTRAINT ck_pagamentos_status CHECK (status IN ('APROVADO', 'RECUSADO'))
);
