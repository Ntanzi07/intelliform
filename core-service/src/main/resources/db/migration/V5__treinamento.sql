-- RF05 / RNF02: solicitações de treinamento de modelos e o histórico de status de cada uma
CREATE TABLE treinamento_solicitacao (
    id                  UUID PRIMARY KEY,
    descricao           VARCHAR(300) NOT NULL,
    quantidade_amostras INTEGER      NOT NULL CHECK (quantidade_amostras BETWEEN 500 AND 50000),
    solicitado_por      VARCHAR(120) NOT NULL,
    status              VARCHAR(20)  NOT NULL CHECK (status IN ('PENDENTE', 'EM_ANDAMENTO', 'CONCLUIDO', 'FALHOU')),
    progresso           INTEGER      NOT NULL DEFAULT 0 CHECK (progresso BETWEEN 0 AND 100),
    mensagem            VARCHAR(500),
    modelo_versao       VARCHAR(40),
    acuracia            NUMERIC(5,4),
    f1_macro            NUMERIC(5,4),
    -- outbox simplificado: fica nulo enquanto a solicitação ainda não foi entregue ao RabbitMQ
    enviada_fila_em     TIMESTAMP WITH TIME ZONE,
    criada_em           TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizada_em       TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_treinamento_nao_enviada ON treinamento_solicitacao (criada_em) WHERE enviada_fila_em IS NULL;

CREATE TABLE treinamento_evento (
    id              UUID PRIMARY KEY,
    solicitacao_id  UUID        NOT NULL REFERENCES treinamento_solicitacao (id) ON DELETE CASCADE,
    status          VARCHAR(20) NOT NULL,
    progresso       INTEGER     NOT NULL,
    mensagem        VARCHAR(500),
    ocorrido_em     TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_treinamento_evento ON treinamento_evento (solicitacao_id, ocorrido_em);
