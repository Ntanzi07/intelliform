package br.com.intelliform.core.treinamento.application.port.in;

import br.com.intelliform.core.treinamento.domain.SolicitacaoTreinamento;

import java.util.List;
import java.util.UUID;

/** Port de entrada: acompanhar o andamento das solicitações (RF05). */
public interface AcompanharTreinamentoUseCase {

    List<SolicitacaoTreinamento> listarRecentes();

    SolicitacaoTreinamento buscar(UUID id);
}
