CREATE TABLE usuarios (
    id          UUID         PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    email       VARCHAR(254) NOT NULL,
    senha_hash  VARCHAR(100) NOT NULL,
    criado_em   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_usuarios_email UNIQUE (email)
);

CREATE TABLE mensagens_processadas (
    message_id     VARCHAR(100) PRIMARY KEY,
    processada_em  TIMESTAMPTZ  NOT NULL
);
