package br.com.intelliform.agent.adapter.out.persistence;

import br.com.intelliform.agent.domain.Acompanhamento;
import br.com.intelliform.agent.domain.PropostaDeAcao;
import br.com.intelliform.agent.domain.RegistroDeAuditoria;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/** Modelos JPA. Ficam no adapter para o domínio não depender de JPA. */
final class Entidades {

    private static final ObjectMapper JSON = new ObjectMapper();

    private Entidades() {
    }

    @Entity
    @Table(name = "proposta_acao")
    static class PropostaEntity {
        @Id
        UUID id;
        @Enumerated(EnumType.STRING)
        PropostaDeAcao.Tipo tipo;
        String resumo;
        String parametros;
        @Enumerated(EnumType.STRING)
        PropostaDeAcao.Status status;
        @Column(name = "solicitante_id")
        String solicitanteId;
        @Column(name = "solicitante_nome")
        String solicitanteNome;
        @Column(name = "criada_em")
        Instant criadaEm;
        @Column(name = "decidida_por")
        String decididaPor;
        @Column(name = "decidida_em")
        Instant decididaEm;
        String resultado;

        static PropostaEntity de(PropostaDeAcao p) {
            var e = new PropostaEntity();
            e.id = p.getId();
            e.tipo = p.getTipo();
            e.resumo = p.getResumo();
            try {
                e.parametros = JSON.writeValueAsString(p.getParametros());
            } catch (JsonProcessingException ex) {
                throw new IllegalStateException(ex);
            }
            e.status = p.getStatus();
            e.solicitanteId = p.getSolicitanteId();
            e.solicitanteNome = p.getSolicitanteNome();
            e.criadaEm = p.getCriadaEm();
            e.decididaPor = p.getDecididaPor();
            e.decididaEm = p.getDecididaEm();
            e.resultado = p.getResultado();
            return e;
        }

        PropostaDeAcao paraDominio() {
            Map<String, String> params;
            try {
                params = JSON.readValue(parametros, new TypeReference<>() {
                });
            } catch (JsonProcessingException ex) {
                throw new IllegalStateException(ex);
            }
            return new PropostaDeAcao(id, tipo, resumo, params, status, solicitanteId, solicitanteNome, criadaEm,
                    decididaPor, decididaEm, resultado);
        }
    }

    @Entity
    @Table(name = "acompanhamento")
    static class AcompanhamentoEntity {
        @Id
        UUID id;
        @Column(name = "colaborador_id")
        UUID colaboradorId;
        @Column(name = "colaborador_nome")
        String colaboradorNome;
        LocalDate data;
        String objetivo;
        @Column(name = "agendado_por")
        String agendadoPor;
        @Column(name = "proposta_id")
        UUID propostaId;
        @Column(name = "criado_em")
        Instant criadoEm;

        static AcompanhamentoEntity de(Acompanhamento a) {
            var e = new AcompanhamentoEntity();
            e.id = a.id();
            e.colaboradorId = a.colaboradorId();
            e.colaboradorNome = a.colaboradorNome();
            e.data = a.data();
            e.objetivo = a.objetivo();
            e.agendadoPor = a.agendadoPor();
            e.propostaId = a.propostaId();
            e.criadoEm = a.criadoEm();
            return e;
        }

        Acompanhamento paraDominio() {
            return new Acompanhamento(id, colaboradorId, colaboradorNome, data, objetivo, agendadoPor, propostaId, criadoEm);
        }
    }

    @Entity
    @Table(name = "auditoria_ferramenta")
    static class AuditoriaEntity {
        @Id
        UUID id;
        @Column(name = "usuario_id")
        String usuarioId;
        @Column(name = "usuario_nome")
        String usuarioNome;
        String papel;
        String ferramenta;
        String argumentos;
        boolean permitido;
        @Column(name = "ocorrido_em")
        Instant ocorridoEm;

        static AuditoriaEntity de(RegistroDeAuditoria r) {
            var e = new AuditoriaEntity();
            e.id = r.id();
            e.usuarioId = r.usuarioId();
            e.usuarioNome = r.usuarioNome();
            e.papel = r.papel();
            e.ferramenta = r.ferramenta();
            e.argumentos = r.argumentos();
            e.permitido = r.permitido();
            e.ocorridoEm = r.ocorridoEm();
            return e;
        }

        RegistroDeAuditoria paraDominio() {
            return new RegistroDeAuditoria(id, usuarioId, usuarioNome, papel, ferramenta, argumentos, permitido, ocorridoEm);
        }
    }
}
