-- RF02: histórico das avaliações de competência classificadas pelo ml-service
CREATE TABLE avaliacao (
    id                  UUID PRIMARY KEY,
    colaborador_id      UUID         NOT NULL REFERENCES colaborador (id) ON DELETE CASCADE,
    area                VARCHAR(40)  NOT NULL,
    anos_experiencia    INTEGER      NOT NULL,
    nota_teorica        NUMERIC(5,2) NOT NULL,
    nota_pratica        NUMERIC(5,2) NOT NULL,
    cursos_concluidos   INTEGER      NOT NULL,
    autoavaliacao       INTEGER      NOT NULL,
    nivel               VARCHAR(20)  NOT NULL CHECK (nivel IN ('BASICO', 'INTERMEDIARIO', 'AVANCADO')),
    confianca           NUMERIC(5,4) NOT NULL,
    modelo_versao       VARCHAR(40)  NOT NULL,
    criada_em           TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_avaliacao_colaborador ON avaliacao (colaborador_id, criada_em DESC);
