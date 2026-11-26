-- Usuários que acessam a plataforma (login com JWT)
CREATE TABLE usuario (
    id          UUID PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    email       VARCHAR(160) NOT NULL UNIQUE,
    senha_hash  VARCHAR(100) NOT NULL,
    papel       VARCHAR(20)  NOT NULL CHECK (papel IN ('ADMIN', 'GESTOR', 'COLABORADOR')),
    criado_em   TIMESTAMP WITH TIME ZONE NOT NULL
);
