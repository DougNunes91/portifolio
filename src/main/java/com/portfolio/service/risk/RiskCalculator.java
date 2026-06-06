package com.portfolio.service.risk;

import com.portfolio.domain.enums.RiskLevel;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Calcula dinamicamente a classificação de risco de um projeto.
 *
 * <p>Regras de negócio:</p>
 * <ul>
 *   <li><b>Baixo</b>: orçamento até R$ 100.000 <em>e</em> prazo ≤ 3 meses.</li>
 *   <li><b>Médio</b>: orçamento entre R$ 100.001 e R$ 500.000 <em>ou</em> prazo entre 3 e 6 meses.</li>
 *   <li><b>Alto</b>: orçamento acima de R$ 500.000 <em>ou</em> prazo superior a 6 meses.</li>
 * </ul>
 *
 * <p>A avaliação é feita do maior para o menor risco. O prazo é calculado de
 * forma exata comparando a previsão de término com a data de início acrescida
 * de 3 e 6 meses (assim, "3 meses e 1 dia" já é considerado superior a 3 meses).</p>
 */
@Component
public class RiskCalculator {

    static final BigDecimal LOW_BUDGET_LIMIT = new BigDecimal("100000");
    static final BigDecimal MEDIUM_BUDGET_LIMIT = new BigDecimal("500000");

    public RiskLevel calculate(BigDecimal totalBudget, LocalDate startDate, LocalDate expectedEndDate) {
        Objects.requireNonNull(totalBudget, "O orçamento é obrigatório para o cálculo de risco");
        Objects.requireNonNull(startDate, "A data de início é obrigatória para o cálculo de risco");
        Objects.requireNonNull(expectedEndDate, "A previsão de término é obrigatória para o cálculo de risco");

        boolean exceedsSixMonths = expectedEndDate.isAfter(startDate.plusMonths(6));
        boolean exceedsThreeMonths = expectedEndDate.isAfter(startDate.plusMonths(3));

        boolean highBudget = totalBudget.compareTo(MEDIUM_BUDGET_LIMIT) > 0;
        boolean mediumBudget = totalBudget.compareTo(LOW_BUDGET_LIMIT) > 0;

        if (highBudget || exceedsSixMonths) {
            return RiskLevel.ALTO;
        }
        if (mediumBudget || exceedsThreeMonths) {
            return RiskLevel.MEDIO;
        }
        return RiskLevel.BAIXO;
    }
}
