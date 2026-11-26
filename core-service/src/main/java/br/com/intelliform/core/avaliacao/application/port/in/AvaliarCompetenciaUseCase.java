package br.com.intelliform.core.avaliacao.application.port.in;

import br.com.intelliform.core.avaliacao.domain.Avaliacao;

import java.util.List;
import java.util.UUID;

/** Port de entrada do RF02: avaliar a competência de um colaborador e consultar o histórico. */
public interface AvaliarCompetenciaUseCase {

    Avaliacao avaliar(UUID colaboradorId, DadosAvaliacao dados);

    List<Avaliacao> historico(UUID colaboradorId);

    record DadosAvaliacao(String area, double notaTeorica, double notaPratica, int cursosConcluidos, int autoavaliacao) {
    }
}
