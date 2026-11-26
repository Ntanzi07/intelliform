-- RF01: cadastro e consulta de colaboradores e cursos
CREATE TABLE colaborador (
    id                UUID PRIMARY KEY,
    nome              VARCHAR(120) NOT NULL,
    email             VARCHAR(160) NOT NULL UNIQUE,
    cargo             VARCHAR(80)  NOT NULL,
    departamento      VARCHAR(80)  NOT NULL,
    anos_experiencia  INTEGER      NOT NULL CHECK (anos_experiencia >= 0),
    criado_em         TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em     TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE curso (
    id             UUID PRIMARY KEY,
    titulo         VARCHAR(150) NOT NULL UNIQUE,
    descricao      VARCHAR(1000) NOT NULL,
    area           VARCHAR(80)  NOT NULL,
    nivel          VARCHAR(20)  NOT NULL CHECK (nivel IN ('BASICO', 'INTERMEDIARIO', 'AVANCADO')),
    carga_horas    INTEGER      NOT NULL CHECK (carga_horas > 0),
    criado_em      TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em  TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_curso_area ON curso (area);
