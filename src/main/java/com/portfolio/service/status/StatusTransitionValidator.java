package com.portfolio.service.status;

import com.portfolio.domain.enums.ProjectStatus;
import com.portfolio.exception.InvalidStatusTransitionException;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Valida as transições de status de um projeto, respeitando a sequência lógica:
 * {@code EM_ANALISE → ANALISE_REALIZADA → ANALISE_APROVADA → INICIADO →
 * PLANEJADO → EM_ANDAMENTO → ENCERRADO}.
 *
 * <p>Não é permitido pular etapas nem retroceder. {@code CANCELADO} pode ser
 * atingido a partir de qualquer status não terminal.</p>
 */
@Component
public class StatusTransitionValidator {

    public boolean isValidTransition(ProjectStatus from, ProjectStatus to) {
        if (from == null || to == null || from == to) {
            return false;
        }
        // De um estado terminal (encerrado/cancelado) não há transição possível.
        if (from.isTerminal()) {
            return false;
        }
        // Cancelamento permitido a qualquer momento (a partir de estado não terminal).
        if (to == ProjectStatus.CANCELADO) {
            return true;
        }
        // Demais transições só podem avançar exatamente uma etapa na sequência.
        return to == next(from);
    }

    public void validate(ProjectStatus from, ProjectStatus to) {
        if (!isValidTransition(from, to)) {
            throw new InvalidStatusTransitionException(from, to);
        }
    }

    private ProjectStatus next(ProjectStatus status) {
        List<ProjectStatus> flow = ProjectStatus.orderedFlow();
        int index = flow.indexOf(status);
        if (index < 0 || index + 1 >= flow.size()) {
            return null;
        }
        return flow.get(index + 1);
    }
}
