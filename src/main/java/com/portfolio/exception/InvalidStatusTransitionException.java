package com.portfolio.exception;

import com.portfolio.domain.enums.ProjectStatus;

/**
 * Lançada quando se tenta efetuar uma transição de status inválida (fora da
 * sequência lógica). Mapeada para HTTP 422.
 */
public class InvalidStatusTransitionException extends BusinessException {

    public InvalidStatusTransitionException(ProjectStatus from, ProjectStatus to) {
        super("Transição de status inválida: não é permitido ir de '%s' para '%s'."
                .formatted(from.getLabel(), to.getLabel()));
    }
}
