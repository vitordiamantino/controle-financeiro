CREATE TABLE usuario (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome       VARCHAR(80)  NOT NULL,
    email      VARCHAR(160) NOT NULL UNIQUE,
    senha_hash VARCHAR(100) NOT NULL,
    demo       BOOLEAN      NOT NULL DEFAULT FALSE,
    criado_em  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE categoria (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id BIGINT      NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    nome       VARCHAR(60) NOT NULL,
    tipo       VARCHAR(7)  NOT NULL CHECK (tipo IN ('RECEITA', 'DESPESA')),
    UNIQUE (usuario_id, nome, tipo)
);

-- O tipo (receita ou despesa) vem da categoria, então o valor é sempre positivo.
CREATE TABLE transacao (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id   BIGINT         NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    categoria_id BIGINT         NOT NULL REFERENCES categoria (id),
    data         DATE           NOT NULL,
    valor        NUMERIC(14, 2) NOT NULL CHECK (valor > 0),
    descricao    VARCHAR(140)   NOT NULL,
    criado_em    TIMESTAMPTZ    NOT NULL DEFAULT now()
);

-- Toda consulta filtra por usuário e período.
CREATE INDEX idx_transacao_usuario_data ON transacao (usuario_id, data DESC);
CREATE INDEX idx_transacao_categoria ON transacao (categoria_id);

CREATE TABLE orcamento (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    usuario_id   BIGINT         NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    categoria_id BIGINT         NOT NULL REFERENCES categoria (id) ON DELETE CASCADE,
    mes          DATE           NOT NULL CHECK (EXTRACT(DAY FROM mes) = 1),
    limite       NUMERIC(14, 2) NOT NULL CHECK (limite > 0),
    UNIQUE (usuario_id, categoria_id, mes)
);
