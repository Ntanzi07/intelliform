package br.com.intelliform.core.curso.application.port.in;

import br.com.intelliform.core.curso.domain.Curso;

import java.util.UUID;

/** Port de entrada: alterações no catálogo de cursos (RF01). */
public interface GerenciarCursoUseCase {

    Curso cadastrar(DadosCurso dados);

    Curso atualizar(UUID id, DadosCurso dados);

    void remover(UUID id);
}
