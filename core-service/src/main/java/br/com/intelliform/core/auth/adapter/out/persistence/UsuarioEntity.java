package br.com.intelliform.core.auth.adapter.out.persistence;

import br.com.intelliform.core.auth.domain.Papel;
import br.com.intelliform.core.auth.domain.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "usuario")
class UsuarioEntity {

    @Id
    private UUID id;
    private String nome;
    private String email;
    @Column(name = "senha_hash")
    private String senhaHash;
    @Enumerated(EnumType.STRING)
    private Papel papel;
    @Column(name = "criado_em")
    private Instant criadoEm;

    protected UsuarioEntity() {
    }

    static UsuarioEntity de(Usuario u) {
        UsuarioEntity e = new UsuarioEntity();
        e.id = u.getId();
        e.nome = u.getNome();
        e.email = u.getEmail();
        e.senhaHash = u.getSenhaHash();
        e.papel = u.getPapel();
        e.criadoEm = u.getCriadoEm();
        return e;
    }

    Usuario paraDominio() {
        return Usuario.restaurar(id, nome, email, senhaHash, papel, criadoEm);
    }
}
