package br.com.intelliform.agent.domain;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * RF04 — ação sugerida por um agente. O agente NUNCA altera nada sozinho: ele cria uma proposta
 * e só o usuário (quem pediu, ou um ADMIN) pode aprovar. Aprovada, a ação é executada.
 */
public class PropostaDeAcao {

    public enum Tipo {
        AGENDAR_ACOMPANHAMENTO,
        SOLICITAR_RETREINO_MODELO
    }

    public enum Status {
        PENDENTE,
        EXECUTADA,
        REJEITADA,
        FALHOU
    }

    private final UUID id;
    private final Tipo tipo;
    private final String resumo;
    private final Map<String, String> parametros;
    private Status status;
    private final String solicitanteId;
    private final String solicitanteNome;
    private final Instant criadaEm;
    private String decididaPor;
    private Instant decididaEm;
    private String resultado;

    public PropostaDeAcao(UUID id, Tipo tipo, String resumo, Map<String, String> parametros, Status status,
                          String solicitanteId, String solicitanteNome, Instant criadaEm, String decididaPor,
                          Instant decididaEm, String resultado) {
        this.id = id;
        this.tipo = tipo;
        this.resumo = resumo;
        this.parametros = Map.copyOf(parametros);
        this.status = status;
        this.solicitanteId = solicitanteId;
        this.solicitanteNome = solicitanteNome;
        this.criadaEm = criadaEm;
        this.decididaPor = decididaPor;
        this.decididaEm = decididaEm;
        this.resultado = resultado;
    }

    public static PropostaDeAcao nova(Tipo tipo, String resumo, Map<String, String> parametros,
                                      UsuarioAutenticado solicitante) {
        return new PropostaDeAcao(UUID.randomUUID(), tipo, resumo, parametros, Status.PENDENTE, solicitante.id(),
                solicitante.nome(), Instant.now(), null, null, null);
    }

    /** Quem pediu a ação ao agente aprova; um ADMIN também pode. */
    public void garantirQuePodeDecidir(UsuarioAutenticado usuario) {
        if (status != Status.PENDENTE) {
            throw new RegraDeNegocioException("Esta proposta já foi decidida (" + status + ")");
        }
        boolean dono = usuario.id().equals(solicitanteId);
        if (!dono && usuario.papel() != UsuarioAutenticado.Papel.ADMIN) {
            throw new AcessoNegadoException("Só quem pediu a ação ou um administrador pode decidir esta proposta");
        }
    }

    public void registrarExecucao(UsuarioAutenticado usuario, boolean sucesso, String resultado) {
        garantirQuePodeDecidir(usuario);
        this.status = sucesso ? Status.EXECUTADA : Status.FALHOU;
        decidir(usuario, resultado);
    }

    public void rejeitar(UsuarioAutenticado usuario) {
        garantirQuePodeDecidir(usuario);
        this.status = Status.REJEITADA;
        decidir(usuario, "Rejeitada pelo usuário");
    }

    private void decidir(UsuarioAutenticado usuario, String resultado) {
        this.decididaPor = usuario.nome();
        this.decididaEm = Instant.now();
        this.resultado = resultado;
    }

    public UUID getId() { return id; }
    public Tipo getTipo() { return tipo; }
    public String getResumo() { return resumo; }
    public Map<String, String> getParametros() { return parametros; }
    public Status getStatus() { return status; }
    public String getSolicitanteId() { return solicitanteId; }
    public String getSolicitanteNome() { return solicitanteNome; }
    public Instant getCriadaEm() { return criadaEm; }
    public String getDecididaPor() { return decididaPor; }
    public Instant getDecididaEm() { return decididaEm; }
    public String getResultado() { return resultado; }
}
