package com.portfolio.exception;

/**
 * Detalhe de um erro de validação de um campo específico.
 */
public record FieldValidationError(String field, String message) {
}
