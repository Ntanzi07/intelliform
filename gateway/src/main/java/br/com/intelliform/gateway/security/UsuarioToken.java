package br.com.intelliform.gateway.security;

/** Quem está chamando, segundo o JWT. É repassado aos serviços internos em cabeçalhos X-Usuario-*. */
public record UsuarioToken(String id, String nome, String email, String papel) {
}
