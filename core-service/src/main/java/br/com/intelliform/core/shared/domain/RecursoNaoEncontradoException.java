package br.com.intelliform.core.shared.domain;

import java.util.UUID;

/** O recurso pedido não existe (vira HTTP 404). */
public class RecursoNaoEncontradoException extends RuntimeException {
    public RecursoNaoEncontradoException(String recurso, UUID id) {
        super(recurso + " não encontrado: " + id);
    }
}
