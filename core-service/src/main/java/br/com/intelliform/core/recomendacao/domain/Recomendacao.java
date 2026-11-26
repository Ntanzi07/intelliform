package br.com.intelliform.core.recomendacao.domain;

import br.com.intelliform.core.curso.domain.Nivel;

import java.util.List;

/**
 * Resultado entregue ao usuário.
 *
 * @param origem IA_RAG quando veio do rag-service; REGRA_BASICA quando a IA estava indisponível (RNF04)
 * @param aviso  mensagem para a tela quando a recomendação é a básica
 */
public record Recomendacao(Nivel nivelConsiderado, String areaConsiderada, Origem origem, String aviso,
                           List<CursoRecomendado> itens) {

    public enum Origem {
        IA_RAG,
        REGRA_BASICA
    }
}
