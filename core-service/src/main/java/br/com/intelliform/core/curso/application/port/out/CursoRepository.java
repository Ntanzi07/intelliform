package br.com.intelliform.core.curso.application.port.out;

import br.com.intelliform.core.curso.application.port.in.FiltroCurso;
import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.shared.domain.Pagina;

import java.util.Optional;
import java.util.UUID;

/** Port de saída do catálogo de cursos. */
public interface CursoRepository {

    Curso salvar(Curso curso);

    Optional<Curso> buscarPorId(UUID id);

    boolean existePorTitulo(String titulo);

    Pagina<Curso> listar(FiltroCurso filtro, int pagina, int tamanho);

    void remover(UUID id);
}
