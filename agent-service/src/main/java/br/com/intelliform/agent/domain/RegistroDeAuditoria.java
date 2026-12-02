package br.com.intelliform.agent.domain;

import java.time.Instant;
import java.util.UUID;

/** RNF03 — rastro de cada uso (ou tentativa) de ferramenta pelo agente. */
public record RegistroDeAuditoria(UUID id, String usuarioId, String usuarioNome, String papel, String ferramenta,
                                  String argumentos, boolean permitido, Instant ocorridoEm) {

    public static RegistroDeAuditoria de(UsuarioAutenticado u, String ferramenta, String argumentos, boolean permitido) {
        String args = argumentos.length() > 500 ? argumentos.substring(0, 497) + "..." : argumentos;
        return new RegistroDeAuditoria(UUID.randomUUID(), u.id(), u.nome(), u.papel().name(), ferramenta, args,
                permitido, Instant.now());
    }
}
