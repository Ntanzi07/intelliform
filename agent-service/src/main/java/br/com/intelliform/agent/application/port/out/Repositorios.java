package br.com.intelliform.agent.application.port.out;

import br.com.intelliform.agent.domain.Acompanhamento;
import br.com.intelliform.agent.domain.PropostaDeAcao;
import br.com.intelliform.agent.domain.RegistroDeAuditoria;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Ports de saída de persistência do agent-service (implementados com JPA no agent_db). */
public final class Repositorios {

    private Repositorios() {
    }

    public interface PropostaRepository {
        PropostaDeAcao salvar(PropostaDeAcao proposta);

        Optional<PropostaDeAcao> buscar(UUID id);

        List<PropostaDeAcao> listar(PropostaDeAcao.Status status, int limite);
    }

    public interface AcompanhamentoRepository {
        Acompanhamento salvar(Acompanhamento acompanhamento);

        List<Acompanhamento> listar(String nomeColaborador, int limite);
    }

    public interface AuditoriaRepository {
        void registrar(RegistroDeAuditoria registro);

        List<RegistroDeAuditoria> listar(int limite);
    }
}
