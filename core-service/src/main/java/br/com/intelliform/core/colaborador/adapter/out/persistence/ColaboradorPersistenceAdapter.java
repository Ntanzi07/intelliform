package br.com.intelliform.core.colaborador.adapter.out.persistence;

import br.com.intelliform.core.colaborador.application.port.out.ColaboradorRepository;
import br.com.intelliform.core.colaborador.domain.Colaborador;
import br.com.intelliform.core.shared.domain.Pagina;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/** Adapter de saída: implementa o port ColaboradorRepository com Spring Data JPA. */
@Component
class ColaboradorPersistenceAdapter implements ColaboradorRepository {

    private final ColaboradorJpaRepository jpa;

    ColaboradorPersistenceAdapter(ColaboradorJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Colaborador salvar(Colaborador colaborador) {
        return jpa.save(ColaboradorEntity.de(colaborador)).paraDominio();
    }

    @Override
    public Optional<Colaborador> buscarPorId(UUID id) {
        return jpa.findById(id).map(ColaboradorEntity::paraDominio);
    }

    @Override
    public boolean existePorEmail(String email) {
        return jpa.existsByEmail(email);
    }

    @Override
    public Pagina<Colaborador> listar(String busca, int pagina, int tamanho) {
        var pageable = PageRequest.of(pagina, tamanho, Sort.by("nome"));
        Page<ColaboradorEntity> page = busca.isEmpty()
                ? jpa.findAll(pageable)
                : jpa.findByNomeContainingIgnoreCaseOrEmailContainingIgnoreCase(busca, busca, pageable);
        return new Pagina<>(page.map(ColaboradorEntity::paraDominio).getContent(), pagina, tamanho, page.getTotalElements());
    }

    @Override
    public void remover(UUID id) {
        jpa.deleteById(id);
    }
}
