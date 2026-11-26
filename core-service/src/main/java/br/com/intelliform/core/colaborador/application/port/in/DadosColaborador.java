package br.com.intelliform.core.colaborador.application.port.in;

/** Dados de entrada para cadastrar ou atualizar um colaborador. */
public record DadosColaborador(String nome, String email, String cargo, String departamento, int anosExperiencia) {
}
