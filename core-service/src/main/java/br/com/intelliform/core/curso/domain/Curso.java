package br.com.intelliform.core.curso.domain;

import br.com.intelliform.core.shared.domain.DadosInvalidosException;
import br.com.intelliform.core.shared.domain.Validacao;

import java.time.Instant;
import java.util.UUID;

/** Curso do catálogo de formação. Entidade de domínio pura. */
public class Curso {

    private final UUID id;
    private String titulo;
    private String descricao;
    private String area;
    private Nivel nivel;
    private int cargaHoras;
    private final Instant criadoEm;
    private Instant atualizadoEm;

    private Curso(UUID id, String titulo, String descricao, String area, Nivel nivel, int cargaHoras,
                  Instant criadoEm, Instant atualizadoEm) {
        this.id = id;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
        aplicar(titulo, descricao, area, nivel, cargaHoras);
    }

    public static Curso novo(String titulo, String descricao, String area, Nivel nivel, int cargaHoras) {
        Instant agora = Instant.now();
        return new Curso(UUID.randomUUID(), titulo, descricao, area, nivel, cargaHoras, agora, agora);
    }

    public static Curso restaurar(UUID id, String titulo, String descricao, String area, Nivel nivel, int cargaHoras,
                                  Instant criadoEm, Instant atualizadoEm) {
        return new Curso(id, titulo, descricao, area, nivel, cargaHoras, criadoEm, atualizadoEm);
    }

    public void atualizar(String titulo, String descricao, String area, Nivel nivel, int cargaHoras) {
        aplicar(titulo, descricao, area, nivel, cargaHoras);
        this.atualizadoEm = Instant.now();
    }

    private void aplicar(String titulo, String descricao, String area, Nivel nivel, int cargaHoras) {
        if (nivel == null) {
            throw new DadosInvalidosException("Nível é obrigatório");
        }
        this.titulo = Validacao.texto(titulo, "Título", 150);
        this.descricao = Validacao.texto(descricao, "Descrição", 1000);
        this.area = Validacao.texto(area, "Área", 80);
        this.nivel = nivel;
        this.cargaHoras = Validacao.minimo(cargaHoras, 1, "Carga horária");
    }

    public UUID getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public String getArea() { return area; }
    public Nivel getNivel() { return nivel; }
    public int getCargaHoras() { return cargaHoras; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}
