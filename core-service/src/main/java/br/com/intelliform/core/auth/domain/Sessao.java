package br.com.intelliform.core.auth.domain;

import java.time.Instant;

/** Resultado de um login: token JWT e dados básicos do usuário. */
public record Sessao(String token, Instant expiraEm, Usuario usuario) {
}
