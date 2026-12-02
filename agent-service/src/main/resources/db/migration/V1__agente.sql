-- RF04: propostas de ação dos agentes (só executam com aprovação do usuário)
CREATE TABLE proposta_acao (
    id               UUID PRIMARY KEY,
    tipo             VARCHAR(40)  NOT NULL,
    resumo           VARCHAR(500) NOT NULL,
    parametros       TEXT         NOT NULL,
    status           VARCHAR(20)  NOT NULL CHECK (status IN ('PENDENTE', 'EXECUTADA', 'REJEITADA', 'FALHOU')),
    solicitante_id   VARCHAR(64)  NOT NULL,
    solicitante_nome VARCHAR(120) NOT NULL,
    criada_em        TIMESTAMP WITH TIME ZONE NOT NULL,
    decidida_por     VARCHAR(120),
    decidida_em      TIMESTAMP WITH TIME ZONE,
    resultado        VARCHAR(500)
);
CREATE INDEX idx_proposta_status ON proposta_acao (status, criada_em DESC);

-- RF04: acompanhamentos agendados depois de aprovados
CREATE TABLE acompanhamento (
    id                UUID PRIMARY KEY,
    colaborador_id    UUID         NOT NULL,
    colaborador_nome  VARCHAR(120) NOT NULL,
    data              DATE         NOT NULL,
    objetivo          VARCHAR(300) NOT NULL,
    agendado_por      VARCHAR(120) NOT NULL,
    proposta_id       UUID         NOT NULL REFERENCES proposta_acao (id),
    criado_em         TIMESTAMP WITH TIME ZONE NOT NULL
);

-- RNF03: toda tentativa de uso de ferramenta pelo agente fica registrada, permitida ou não
CREATE TABLE auditoria_ferramenta (
    id           UUID PRIMARY KEY,
    usuario_id   VARCHAR(64)  NOT NULL,
    usuario_nome VARCHAR(120) NOT NULL,
    papel        VARCHAR(20)  NOT NULL,
    ferramenta   VARCHAR(60)  NOT NULL,
    argumentos   VARCHAR(500) NOT NULL,
    permitido    BOOLEAN      NOT NULL,
    ocorrido_em  TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_auditoria_data ON auditoria_ferramenta (ocorrido_em DESC);
