package br.com.intelliform.agent.application.service;

import br.com.intelliform.agent.application.port.out.Repositorios.AcompanhamentoRepository;
import br.com.intelliform.agent.application.port.out.Repositorios.AuditoriaRepository;
import br.com.intelliform.agent.domain.Acompanhamento;
import br.com.intelliform.agent.domain.RegistroDeAuditoria;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Consultas de leitura para as telas: acompanhamentos agendados e trilha de auditoria. */
@Service
@Transactional(readOnly = true)
public class ConsultasService {

    private final AcompanhamentoRepository acompanhamentos;
    private final AuditoriaRepository auditoria;

    public ConsultasService(AcompanhamentoRepository acompanhamentos, AuditoriaRepository auditoria) {
        this.acompanhamentos = acompanhamentos;
        this.auditoria = auditoria;
    }

    public List<Acompanhamento> acompanhamentos() {
        return acompanhamentos.listar(null, 50);
    }

    public List<RegistroDeAuditoria> auditoria() {
        return auditoria.listar(100);
    }
}
