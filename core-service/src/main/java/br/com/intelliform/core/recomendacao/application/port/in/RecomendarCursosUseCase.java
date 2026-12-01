package br.com.intelliform.core.recomendacao.application.port.in;

import br.com.intelliform.core.recomendacao.domain.Recomendacao;

import java.util.Map;
import java.util.UUID;

/** Port de entrada do RF03: recomendar cursos para um colaborador. */
public interface RecomendarCursosUseCase {

    Recomendacao recomendar(UUID colaboradorId);

    /** Estado da integração com a IA (circuito fechado, aberto...), para a tela e o vídeo. */
    Map<String, Object> estadoDaIa();
}
