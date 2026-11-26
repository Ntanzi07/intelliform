package br.com.intelliform.agent.domain;

/** Usuário da conversa, recebido do gateway (cabeçalhos X-Usuario-*), já autenticado pelo JWT. */
public record UsuarioAutenticado(String id, String nome, String email, Papel papel) {

    public enum Papel {
        ADMIN,
        GESTOR,
        COLABORADOR
    }

    public boolean gestao() {
        return papel == Papel.ADMIN || papel == Papel.GESTOR;
    }
}
