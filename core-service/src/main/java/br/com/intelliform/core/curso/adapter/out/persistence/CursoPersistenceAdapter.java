package br.com.intelliform.core.curso.adapter.out.persistence;

import br.com.intelliform.core.curso.application.port.in.FiltroCurso;
import br.com.intelliform.core.curso.application.port.out.CursoRepository;
import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.shared.domain.Pagina;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/** Adapter de saída: implementa o port CursoRepository com Spring Data JPA (filtros via Specification). */
@Component
class CursoPersistenceAdapter implements CursoRepository {

    private final CursoJpaRepository jpa;

    CursoPersistenceAdapter(CursoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Curso salvar(Curso curso) {
        return jpa.save(CursoEntity.de(curso)).paraDominio();
    }

    @Override
    public Optional<Curso> buscarPorId(UUID id) {
        return jpa.findById(id).map(CursoEntity::paraDominio);
    }

    @Override
    public boolean existePorTitulo(String titulo) {
        return jpa.existsByTituloIgnoreCase(titulo);
    }

    @Override
    public Pagina<Curso> listar(FiltroCurso filtro, int pagina, int tamanho) {
        Specification<CursoEntity> spec = (root, query, cb) -> cb.conjunction();
        if (temTexto(filtro.busca())) {
            String padrao = "%" + filtro.busca().trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("titulo")), padrao),
                    cb.like(cb.lower(root.get("descricao")), padrao)));
        }
        if (temTexto(filtro.area())) {
            spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("area")), filtro.area().trim().toLowerCase()));
        }
        if (filtro.nivel() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("nivel"), filtro.nivel()));
        }
        var page = jpa.findAll(spec, PageRequest.of(pagina, tamanho, Sort.by("area", "titulo")));
        return new Pagina<>(page.map(CursoEntity::paraDominio).getContent(), pagina, tamanho, page.getTotalElements());
    }

    @Override
    public void remover(UUID id) {
        jpa.deleteById(id);
    }

    private static boolean temTexto(String valor) {
        return valor != null && !valor.isBlank();
    }
}
