package br.com.intelliform.core.colaborador.application.port.out;

import br.com.intelliform.core.colaborador.domain.Colaborador;
import br.com.intelliform.core.shared.domain.Pagina;

import java.util.Optional;
import java.util.UUID;

/** Port de saída: o que o caso de uso precisa do armazenamento. A implementação JPA fica no adapter. */
public interface ColaboradorRepository {

    Colaborador salvar(Colaborador colaborador);

    Optional<Colaborador> buscarPorId(UUID id);

    boolean existePorEmail(String email);

    Pagina<Colaborador> listar(String busca, int pagina, int tamanho);

    void remover(UUID id);
}
