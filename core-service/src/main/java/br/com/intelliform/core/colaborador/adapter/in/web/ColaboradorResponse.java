package br.com.intelliform.core.colaborador.adapter.in.web;

import br.com.intelliform.core.colaborador.domain.Colaborador;

import java.time.Instant;
import java.util.UUID;

public record ColaboradorResponse(UUID id, String nome, String email, String cargo, String departamento,
                                  int anosExperiencia, Instant criadoEm, Instant atualizadoEm) {

    static ColaboradorResponse de(Colaborador c) {
        return new ColaboradorResponse(c.getId(), c.getNome(), c.getEmail(), c.getCargo(), c.getDepartamento(),
                c.getAnosExperiencia(), c.getCriadoEm(), c.getAtualizadoEm());
    }
}
