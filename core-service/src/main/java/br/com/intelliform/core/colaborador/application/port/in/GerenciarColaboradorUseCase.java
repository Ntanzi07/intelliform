package br.com.intelliform.core.colaborador.application.port.in;

import br.com.intelliform.core.colaborador.domain.Colaborador;

import java.util.UUID;

/** Port de entrada: alterações no cadastro de colaboradores (RF01). */
public interface GerenciarColaboradorUseCase {

    Colaborador cadastrar(DadosColaborador dados);

    Colaborador atualizar(UUID id, DadosColaborador dados);

    void remover(UUID id);
}
