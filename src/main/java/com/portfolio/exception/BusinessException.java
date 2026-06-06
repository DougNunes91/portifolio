package com.portfolio.exception;

/**
 * Lançada quando uma regra de negócio é violada. Mapeada para HTTP 422
 * (Unprocessable Entity).
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
