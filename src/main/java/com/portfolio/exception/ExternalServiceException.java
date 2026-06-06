package com.portfolio.exception;

/**
 * Lançada quando a comunicação com a API externa de membros falha.
 * Mapeada para HTTP 502 (Bad Gateway).
 */
public class ExternalServiceException extends RuntimeException {

    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }

    public ExternalServiceException(String message) {
        super(message);
    }
}
