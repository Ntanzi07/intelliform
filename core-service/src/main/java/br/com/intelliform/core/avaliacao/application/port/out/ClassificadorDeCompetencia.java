package br.com.intelliform.core.avaliacao.application.port.out;

import br.com.intelliform.core.avaliacao.domain.RespostasAvaliacao;
import br.com.intelliform.core.avaliacao.domain.ResultadoClassificacao;

/**
 * Port de saída para o modelo de ML. Hoje é implementado por uma chamada REST ao ml-service;
 * trocar de modelo ou de serviço muda só o adapter.
 */
public interface ClassificadorDeCompetencia {

    ResultadoClassificacao classificar(RespostasAvaliacao respostas);
}
