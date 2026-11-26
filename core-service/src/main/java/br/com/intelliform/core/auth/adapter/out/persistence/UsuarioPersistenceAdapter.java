package br.com.intelliform.core.auth.adapter.out.persistence;

import br.com.intelliform.core.auth.application.port.out.UsuarioRepository;
import br.com.intelliform.core.auth.domain.Usuario;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class UsuarioPersistenceAdapter implements UsuarioRepository {

    private final UsuarioJpaRepository jpa;

    UsuarioPersistenceAdapter(UsuarioJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Usuario salvar(Usuario usuario) {
        return jpa.save(UsuarioEntity.de(usuario)).paraDominio();
    }

    @Override
    public Optional<Usuario> buscarPorEmail(String email) {
        return jpa.findByEmail(email).map(UsuarioEntity::paraDominio);
    }

    @Override
    public boolean existePorEmail(String email) {
        return jpa.existsByEmail(email);
    }
}
