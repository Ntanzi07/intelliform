package br.com.intelliform.core.colaborador.application.port.in;

import br.com.intelliform.core.colaborador.domain.Colaborador;
import br.com.intelliform.core.shared.domain.Pagina;

import java.util.UUID;

/** Port de entrada: consulta de colaboradores (RF01). */
public interface ConsultarColaboradorUseCase {

    Colaborador buscarPorId(UUID id);

    /** @param busca trecho do nome ou e-mail; vazio lista todos */
    Pagina<Colaborador> listar(String busca, int pagina, int tamanho);
}
