CREATE TABLE usuarios (
    id                  UUID         PRIMARY KEY,
    nome                VARCHAR(120) NOT NULL,
    email               VARCHAR(254) NOT NULL,
    senha_hash          VARCHAR(100) NOT NULL,
    criado_em           TIMESTAMPTZ  NOT NULL,
    email_confirmado_em TIMESTAMPTZ,
    CONSTRAINT uk_usuarios_email UNIQUE (email)
);

CREATE TABLE confirmacoes_email (
    usuario_id  UUID        PRIMARY KEY REFERENCES usuarios (id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL,
    expira_em   TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_confirmacoes_email_token UNIQUE (token_hash)
);

CREATE TABLE mensagens_processadas (
    message_id     VARCHAR(100) PRIMARY KEY,
    processada_em  TIMESTAMPTZ  NOT NULL
);
