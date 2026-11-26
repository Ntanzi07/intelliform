package br.com.intelliform.core.curso.application.port.in;

import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.shared.domain.Pagina;

import java.util.UUID;

/** Port de entrada: consulta do catálogo de cursos (RF01). */
public interface ConsultarCursoUseCase {

    Curso buscarPorId(UUID id);

    Pagina<Curso> listar(FiltroCurso filtro, int pagina, int tamanho);
}
