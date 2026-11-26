package br.com.intelliform.core.colaborador.adapter.out.persistence;

import br.com.intelliform.core.colaborador.domain.Colaborador;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Modelo JPA da tabela colaborador. Fica no adapter para o domínio não depender de JPA. */
@Entity
@Table(name = "colaborador")
class ColaboradorEntity {

    @Id
    private UUID id;
    private String nome;
    private String email;
    private String cargo;
    private String departamento;
    @Column(name = "anos_experiencia")
    private int anosExperiencia;
    @Column(name = "criado_em")
    private Instant criadoEm;
    @Column(name = "atualizado_em")
    private Instant atualizadoEm;

    protected ColaboradorEntity() {
    }

    static ColaboradorEntity de(Colaborador c) {
        ColaboradorEntity e = new ColaboradorEntity();
        e.id = c.getId();
        e.nome = c.getNome();
        e.email = c.getEmail();
        e.cargo = c.getCargo();
        e.departamento = c.getDepartamento();
        e.anosExperiencia = c.getAnosExperiencia();
        e.criadoEm = c.getCriadoEm();
        e.atualizadoEm = c.getAtualizadoEm();
        return e;
    }

    Colaborador paraDominio() {
        return Colaborador.restaurar(id, nome, email, cargo, departamento, anosExperiencia, criadoEm, atualizadoEm);
    }
}
