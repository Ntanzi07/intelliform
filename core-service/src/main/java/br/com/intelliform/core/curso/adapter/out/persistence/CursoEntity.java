package br.com.intelliform.core.curso.adapter.out.persistence;

import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.curso.domain.Nivel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "curso")
class CursoEntity {

    @Id
    private UUID id;
    private String titulo;
    private String descricao;
    private String area;
    @Enumerated(EnumType.STRING)
    private Nivel nivel;
    @Column(name = "carga_horas")
    private int cargaHoras;
    @Column(name = "criado_em")
    private Instant criadoEm;
    @Column(name = "atualizado_em")
    private Instant atualizadoEm;

    protected CursoEntity() {
    }

    static CursoEntity de(Curso c) {
        CursoEntity e = new CursoEntity();
        e.id = c.getId();
        e.titulo = c.getTitulo();
        e.descricao = c.getDescricao();
        e.area = c.getArea();
        e.nivel = c.getNivel();
        e.cargaHoras = c.getCargaHoras();
        e.criadoEm = c.getCriadoEm();
        e.atualizadoEm = c.getAtualizadoEm();
        return e;
    }

    Curso paraDominio() {
        return Curso.restaurar(id, titulo, descricao, area, nivel, cargaHoras, criadoEm, atualizadoEm);
    }
}
