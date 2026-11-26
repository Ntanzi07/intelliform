package br.com.intelliform.core.auth.domain;

import br.com.intelliform.core.shared.domain.Validacao;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Usuário que acessa a plataforma. Guarda só o hash da senha, nunca a senha. */
public class Usuario {

    private final UUID id;
    private final String nome;
    private final String email;
    private final String senhaHash;
    private final Papel papel;
    private final Instant criadoEm;

    private Usuario(UUID id, String nome, String email, String senhaHash, Papel papel, Instant criadoEm) {
        this.id = id;
        this.nome = Validacao.texto(nome, "Nome", 120);
        this.email = Validacao.email(email);
        this.senhaHash = Objects.requireNonNull(senhaHash);
        this.papel = Objects.requireNonNull(papel);
        this.criadoEm = criadoEm;
    }

    public static Usuario novo(String nome, String email, String senhaHash, Papel papel) {
        return new Usuario(UUID.randomUUID(), nome, email, senhaHash, papel, Instant.now());
    }

    public static Usuario restaurar(UUID id, String nome, String email, String senhaHash, Papel papel, Instant criadoEm) {
        return new Usuario(id, nome, email, senhaHash, papel, criadoEm);
    }

    public UUID getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getSenhaHash() { return senhaHash; }
    public Papel getPapel() { return papel; }
    public Instant getCriadoEm() { return criadoEm; }
}
