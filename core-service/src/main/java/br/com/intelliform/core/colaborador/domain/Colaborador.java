package br.com.intelliform.core.colaborador.domain;

import br.com.intelliform.core.shared.domain.Validacao;

import java.time.Instant;
import java.util.UUID;

/** Colaborador da empresa. Entidade de domínio pura: não conhece Spring nem JPA. */
public class Colaborador {

    private final UUID id;
    private String nome;
    private String email;
    private String cargo;
    private String departamento;
    private int anosExperiencia;
    private final Instant criadoEm;
    private Instant atualizadoEm;

    private Colaborador(UUID id, String nome, String email, String cargo, String departamento,
                        int anosExperiencia, Instant criadoEm, Instant atualizadoEm) {
        this.id = id;
        this.criadoEm = criadoEm;
        this.atualizadoEm = atualizadoEm;
        aplicar(nome, email, cargo, departamento, anosExperiencia);
    }

    public static Colaborador novo(String nome, String email, String cargo, String departamento, int anosExperiencia) {
        Instant agora = Instant.now();
        return new Colaborador(UUID.randomUUID(), nome, email, cargo, departamento, anosExperiencia, agora, agora);
    }

    /** Reconstrói um colaborador já salvo (usado pelo adapter de persistência). */
    public static Colaborador restaurar(UUID id, String nome, String email, String cargo, String departamento,
                                        int anosExperiencia, Instant criadoEm, Instant atualizadoEm) {
        return new Colaborador(id, nome, email, cargo, departamento, anosExperiencia, criadoEm, atualizadoEm);
    }

    public void atualizar(String nome, String email, String cargo, String departamento, int anosExperiencia) {
        aplicar(nome, email, cargo, departamento, anosExperiencia);
        this.atualizadoEm = Instant.now();
    }

    private void aplicar(String nome, String email, String cargo, String departamento, int anosExperiencia) {
        this.nome = Validacao.texto(nome, "Nome", 120);
        this.email = Validacao.email(email);
        this.cargo = Validacao.texto(cargo, "Cargo", 80);
        this.departamento = Validacao.texto(departamento, "Departamento", 80);
        this.anosExperiencia = Validacao.minimo(anosExperiencia, 0, "Anos de experiência");
    }

    public UUID getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getCargo() { return cargo; }
    public String getDepartamento() { return departamento; }
    public int getAnosExperiencia() { return anosExperiencia; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}
