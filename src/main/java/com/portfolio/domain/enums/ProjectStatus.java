package com.portfolio.domain.enums;

import java.util.Arrays;
import java.util.List;

/**
 * Status possíveis de um projeto.
 *
 * <p>Os status são fixos (não cadastráveis) e seguem uma sequência lógica:
 * {@code EM_ANALISE → ANALISE_REALIZADA → ANALISE_APROVADA → INICIADO →
 * PLANEJADO → EM_ANDAMENTO → ENCERRADO}.</p>
 *
 * <p>{@link #CANCELADO} é um estado especial que pode ser atingido a partir de
 * qualquer status não terminal.</p>
 */
public enum ProjectStatus {

    EM_ANALISE("em análise", 0),
    ANALISE_REALIZADA("análise realizada", 1),
    ANALISE_APROVADA("análise aprovada", 2),
    INICIADO("iniciado", 3),
    PLANEJADO("planejado", 4),
    EM_ANDAMENTO("em andamento", 5),
    ENCERRADO("encerrado", 6),
    CANCELADO("cancelado", -1);

    private final String label;
    private final int sequence;

    ProjectStatus(String label, int sequence) {
        this.label = label;
        this.sequence = sequence;
    }

    public String getLabel() {
        return label;
    }

    /** Estados a partir dos quais nenhuma nova transição é permitida. */
    public boolean isTerminal() {
        return this == ENCERRADO || this == CANCELADO;
    }

    /**
     * Indica se o projeto não pode ser excluído neste status.
     * Regra de negócio: projetos {@code iniciado}, {@code em andamento} e
     * {@code encerrado} não podem ser excluídos.
     */
    public boolean blocksDeletion() {
        return this == INICIADO || this == EM_ANDAMENTO || this == ENCERRADO;
    }

    /**
     * Sequência ordenada (sem o estado especial {@code CANCELADO}) usada para
     * validar transições "passo a passo".
     */
    public static List<ProjectStatus> orderedFlow() {
        return Arrays.stream(values())
                .filter(status -> status != CANCELADO)
                .sorted((a, b) -> Integer.compare(a.sequence, b.sequence))
                .toList();
    }
}
