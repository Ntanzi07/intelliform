package br.com.intelliform.core.treinamento.application.port.in;

import br.com.intelliform.core.treinamento.domain.SolicitacaoTreinamento;

/** Port de entrada: pedir o treinamento de um novo modelo (RNF02: aceito mesmo com o ML fora do ar). */
public interface SolicitarTreinamentoUseCase {

    SolicitacaoTreinamento solicitar(String descricao, int quantidadeAmostras, String solicitadoPor);
}
