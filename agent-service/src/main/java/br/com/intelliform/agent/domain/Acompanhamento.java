package br.com.intelliform.agent.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Reunião de acompanhamento agendada a partir de uma proposta aprovada. */
public record Acompanhamento(UUID id, UUID colaboradorId, String colaboradorNome, LocalDate data, String objetivo,
                             String agendadoPor, UUID propostaId, Instant criadoEm) {
}
