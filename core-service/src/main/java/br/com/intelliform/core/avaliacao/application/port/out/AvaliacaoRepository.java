package br.com.intelliform.core.avaliacao.application.port.out;

import br.com.intelliform.core.avaliacao.domain.Avaliacao;

import java.util.List;
import java.util.UUID;

public interface AvaliacaoRepository {

    Avaliacao salvar(Avaliacao avaliacao);

    List<Avaliacao> listarPorColaborador(UUID colaboradorId);
}
