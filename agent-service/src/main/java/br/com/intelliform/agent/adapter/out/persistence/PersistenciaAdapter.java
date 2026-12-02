package br.com.intelliform.agent.adapter.out.persistence;

import br.com.intelliform.agent.adapter.out.persistence.Entidades.AcompanhamentoEntity;
import br.com.intelliform.agent.adapter.out.persistence.Entidades.AuditoriaEntity;
import br.com.intelliform.agent.adapter.out.persistence.Entidades.PropostaEntity;
import br.com.intelliform.agent.application.port.out.Repositorios;
import br.com.intelliform.agent.domain.Acompanhamento;
import br.com.intelliform.agent.domain.PropostaDeAcao;
import br.com.intelliform.agent.domain.RegistroDeAuditoria;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adapter de saída: implementa os três ports de persistência com Spring Data JPA. */
@Component
class PersistenciaAdapter implements Repositorios.PropostaRepository, Repositorios.AcompanhamentoRepository,
        Repositorios.AuditoriaRepository {

    private final PropostaJpa propostas;
    private final AcompanhamentoJpa acompanhamentos;
    private final AuditoriaJpa auditoria;

    PersistenciaAdapter(PropostaJpa propostas, AcompanhamentoJpa acompanhamentos, AuditoriaJpa auditoria) {
        this.propostas = propostas;
        this.acompanhamentos = acompanhamentos;
        this.auditoria = auditoria;
    }

    @Override
    public PropostaDeAcao salvar(PropostaDeAcao proposta) {
        return propostas.save(PropostaEntity.de(proposta)).paraDominio();
    }

    @Override
    public Optional<PropostaDeAcao> buscar(UUID id) {
        return propostas.findById(id).map(PropostaEntity::paraDominio);
    }

    @Override
    public List<PropostaDeAcao> listar(PropostaDeAcao.Status status, int limite) {
        var pagina = PageRequest.of(0, limite, Sort.by(Sort.Direction.DESC, "criadaEm"));
        var lista = status == null ? propostas.findAll(pagina).getContent() : propostas.findByStatus(status, pagina);
        return lista.stream().map(PropostaEntity::paraDominio).toList();
    }

    @Override
    public Acompanhamento salvar(Acompanhamento acompanhamento) {
        return acompanhamentos.save(AcompanhamentoEntity.de(acompanhamento)).paraDominio();
    }

    @Override
    public List<Acompanhamento> listar(String nomeColaborador, int limite) {
        var pagina = PageRequest.of(0, limite, Sort.by("data"));
        var lista = nomeColaborador == null ? acompanhamentos.findAll(pagina).getContent()
                : acompanhamentos.findByColaboradorNomeContainingIgnoreCase(nomeColaborador, pagina);
        return lista.stream().map(AcompanhamentoEntity::paraDominio).toList();
    }

    /** Transação própria: a auditoria fica gravada mesmo se o resto da operação falhar. */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(RegistroDeAuditoria registro) {
        auditoria.save(AuditoriaEntity.de(registro));
    }

    @Override
    public List<RegistroDeAuditoria> listar(int limite) {
        return auditoria.findAll(PageRequest.of(0, limite, Sort.by(Sort.Direction.DESC, "ocorridoEm")))
                .map(AuditoriaEntity::paraDominio).getContent();
    }
}
