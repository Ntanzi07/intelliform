package br.com.intelliform.core.avaliacao.domain;

import br.com.intelliform.core.curso.domain.Nivel;
import br.com.intelliform.core.shared.domain.DadosInvalidosException;

import java.time.Instant;
import java.util.UUID;

/**
 * Avaliação de competência de um colaborador e o nível atribuído pelo modelo de ML (RF02).
 * Os níveis são os mesmos do catálogo de cursos, para depois recomendar cursos do nível certo.
 */
public record Avaliacao(
        UUID id,
        UUID colaboradorId,
        RespostasAvaliacao respostas,
        Nivel nivel,
        double confianca,
        String modeloVersao,
        Instant criadaEm) {

    public Avaliacao {
        if (colaboradorId == null || respostas == null || nivel == null) {
            throw new DadosInvalidosException("Avaliação incompleta");
        }
        if (confianca < 0 || confianca > 1) {
            throw new DadosInvalidosException("Confiança deve estar entre 0 e 1");
        }
    }

    public static Avaliacao nova(UUID colaboradorId, RespostasAvaliacao respostas, ResultadoClassificacao resultado) {
        return new Avaliacao(UUID.randomUUID(), colaboradorId, respostas, resultado.nivel(),
                resultado.confianca(), resultado.modeloVersao(), Instant.now());
    }
}
