package com.portfolio.exception;

/**
 * Lançada quando um recurso solicitado não é encontrado. Mapeada para HTTP 404.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException of(String resource, Object id) {
        return new ResourceNotFoundException("%s não encontrado(a) para o identificador: %s".formatted(resource, id));
    }
}
