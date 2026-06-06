package com.portfolio.service.risk;

import com.portfolio.domain.enums.RiskLevel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RiskCalculatorTest {

    private final RiskCalculator calculator = new RiskCalculator();

    @DisplayName("Classifica o risco conforme orçamento e prazo")
    @ParameterizedTest(name = "[{index}] orçamento={0}, {1} a {2} => {3}")
    @CsvSource({
            // Baixo: até 100.000 E prazo <= 3 meses
            "100000,    2026-01-01, 2026-04-01, BAIXO",  // exatamente 100.000 e exatamente 3 meses
            "50000,     2026-01-01, 2026-02-01, BAIXO",
            "1,         2026-01-01, 2026-01-15, BAIXO",
            // Médio: 100.001 a 500.000 OU prazo entre 3 e 6 meses
            "100000.01, 2026-01-01, 2026-02-01, MEDIO",  // orçamento ultrapassa o limite baixo
            "500000,    2026-01-01, 2026-02-01, MEDIO",  // exatamente 500.000 ainda é médio
            "50000,     2026-01-01, 2026-04-02, MEDIO",  // prazo de 3 meses + 1 dia
            "50000,     2026-01-01, 2026-07-01, MEDIO",  // prazo de exatamente 6 meses
            // Alto: acima de 500.000 OU prazo superior a 6 meses
            "500000.01, 2026-01-01, 2026-02-01, ALTO",   // orçamento ultrapassa 500.000
            "50000,     2026-01-01, 2026-07-02, ALTO",   // prazo de 6 meses + 1 dia
            "600000,    2026-01-01, 2027-06-01, ALTO"    // orçamento e prazo altos
    })
    void shouldClassifyRisk(BigDecimal budget, LocalDate start, LocalDate expectedEnd, RiskLevel expectedRisk) {
        assertThat(calculator.calculate(budget, start, expectedEnd)).isEqualTo(expectedRisk);
    }

    @Test
    @DisplayName("Orçamento alto prevalece mesmo com prazo curto")
    void highBudgetShortDeadlineIsHighRisk() {
        RiskLevel risk = calculator.calculate(new BigDecimal("750000"),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 20));
        assertThat(risk).isEqualTo(RiskLevel.ALTO);
    }

    @Test
    @DisplayName("Prazo longo prevalece mesmo com orçamento baixo")
    void longDeadlineLowBudgetIsHighRisk() {
        RiskLevel risk = calculator.calculate(new BigDecimal("10000"),
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 1));
        assertThat(risk).isEqualTo(RiskLevel.ALTO);
    }

    @Test
    @DisplayName("Lança exceção para argumentos nulos")
    void shouldRejectNullArguments() {
        LocalDate date = LocalDate.of(2026, 1, 1);
        assertThatThrownBy(() -> calculator.calculate(null, date, date))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> calculator.calculate(BigDecimal.TEN, null, date))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> calculator.calculate(BigDecimal.TEN, date, null))
                .isInstanceOf(NullPointerException.class);
    }
}
