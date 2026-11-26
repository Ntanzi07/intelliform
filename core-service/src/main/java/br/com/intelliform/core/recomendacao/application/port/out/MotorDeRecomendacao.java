package br.com.intelliform.core.recomendacao.application.port.out;

import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.recomendacao.domain.CursoRecomendado;
import br.com.intelliform.core.recomendacao.domain.MotorIndisponivelException;
import br.com.intelliform.core.recomendacao.domain.PerfilRecomendacao;

import java.util.List;
import java.util.Map;

/**
 * Port de saída para o motor de recomendação com IA. Hoje é o rag-service (Python + pgvector +
 * Ollama). Ele evolui sozinho (modelo, documentos, ranking) sem mudar nada aqui (RNF04).
 */
public interface MotorDeRecomendacao {

    /** @throws MotorIndisponivelException se a IA não responder ou o circuito estiver aberto */
    List<CursoRecomendado> recomendar(PerfilRecomendacao perfil, List<Curso> catalogo, int limite);

    Map<String, Object> estado();
}
