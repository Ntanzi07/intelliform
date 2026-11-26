package br.com.intelliform.agent.application.service;

import br.com.intelliform.agent.application.port.out.CorePort;
import br.com.intelliform.agent.application.port.out.Repositorios.AcompanhamentoRepository;
import br.com.intelliform.agent.application.port.out.Repositorios.AuditoriaRepository;
import br.com.intelliform.agent.application.port.out.Repositorios.PropostaRepository;
import br.com.intelliform.agent.domain.Acompanhamento;
import br.com.intelliform.agent.domain.NaoEncontradoException;
import br.com.intelliform.agent.domain.PropostaDeAcao;
import br.com.intelliform.agent.domain.RegistroDeAuditoria;
import br.com.intelliform.agent.domain.ServicoExternoException;
import br.com.intelliform.agent.domain.UsuarioAutenticado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** RF04 — a autorização do usuário: aprovar executa a ação; rejeitar descarta. */
@Service
public class PropostaService {

    private final PropostaRepository propostas;
    private final AcompanhamentoRepository acompanhamentos;
    private final AuditoriaRepository auditoria;
    private final CorePort core;

    public PropostaService(PropostaRepository propostas, AcompanhamentoRepository acompanhamentos,
                           AuditoriaRepository auditoria, CorePort core) {
        this.propostas = propostas;
        this.acompanhamentos = acompanhamentos;
        this.auditoria = auditoria;
        this.core = core;
    }

    /** ADMIN vê todas; os demais veem as que pediram. */
    @Transactional(readOnly = true)
    public List<PropostaDeAcao> listar(UsuarioAutenticado usuario, PropostaDeAcao.Status status) {
        return propostas.listar(status, 50).stream()
                .filter(p -> usuario.papel() == UsuarioAutenticado.Papel.ADMIN || p.getSolicitanteId().equals(usuario.id()))
                .toList();
    }

    @Transactional
    public PropostaDeAcao aprovar(UUID id, UsuarioAutenticado usuario) {
        PropostaDeAcao proposta = buscar(id);
        proposta.garantirQuePodeDecidir(usuario);
        auditoria.registrar(RegistroDeAuditoria.de(usuario, "aprovarProposta", proposta.getResumo(), true));
        try {
            String resultado = executar(proposta, usuario);
            proposta.registrarExecucao(usuario, true, resultado);
        } catch (ServicoExternoException e) {
            proposta.registrarExecucao(usuario, false, "Falhou ao executar: " + e.getMessage());
        }
        return propostas.salvar(proposta);
    }

    @Transactional
    public PropostaDeAcao rejeitar(UUID id, UsuarioAutenticado usuario) {
        PropostaDeAcao proposta = buscar(id);
        proposta.rejeitar(usuario);
        auditoria.registrar(RegistroDeAuditoria.de(usuario, "rejeitarProposta", proposta.getResumo(), true));
        return propostas.salvar(proposta);
    }

    private String executar(PropostaDeAcao proposta, UsuarioAutenticado usuario) {
        var p = proposta.getParametros();
        return switch (proposta.getTipo()) {
            case AGENDAR_ACOMPANHAMENTO -> {
                var acompanhamento = acompanhamentos.salvar(new Acompanhamento(UUID.randomUUID(),
                        UUID.fromString(p.get("colaboradorId")), p.get("colaboradorNome"), LocalDate.parse(p.get("data")),
                        p.get("objetivo"), usuario.nome(), proposta.getId(), Instant.now()));
                yield "Acompanhamento agendado para " + acompanhamento.data();
            }
            case SOLICITAR_RETREINO_MODELO -> {
                UUID treinamento = core.solicitarTreinamento(p.get("descricao"),
                        Integer.parseInt(p.get("quantidadeAmostras")), usuario.nome());
                yield "Treinamento solicitado (id " + treinamento + "); acompanhe na tela Treinamentos";
            }
        };
    }

    private PropostaDeAcao buscar(UUID id) {
        return propostas.buscar(id).orElseThrow(() -> new NaoEncontradoException("Proposta não encontrada: " + id));
    }
}
