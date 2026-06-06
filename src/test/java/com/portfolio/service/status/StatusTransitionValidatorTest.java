package com.portfolio.service.status;

import com.portfolio.domain.enums.ProjectStatus;
import com.portfolio.exception.InvalidStatusTransitionException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StatusTransitionValidatorTest {

    private final StatusTransitionValidator validator = new StatusTransitionValidator();

    @DisplayName("Permite avançar exatamente uma etapa na sequência")
    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "EM_ANALISE,       ANALISE_REALIZADA",
            "ANALISE_REALIZADA, ANALISE_APROVADA",
            "ANALISE_APROVADA, INICIADO",
            "INICIADO,         PLANEJADO",
            "PLANEJADO,        EM_ANDAMENTO",
            "EM_ANDAMENTO,     ENCERRADO"
    })
    void allowsSequentialTransitions(ProjectStatus from, ProjectStatus to) {
        assertThat(validator.isValidTransition(from, to)).isTrue();
    }

    @DisplayName("Bloqueia pular etapas")
    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "EM_ANALISE,   ANALISE_APROVADA",
            "EM_ANALISE,   INICIADO",
            "ANALISE_APROVADA, EM_ANDAMENTO",
            "INICIADO,     ENCERRADO"
    })
    void blocksSkippingSteps(ProjectStatus from, ProjectStatus to) {
        assertThat(validator.isValidTransition(from, to)).isFalse();
    }

    @DisplayName("Bloqueia retroceder etapas")
    @Test
    void blocksGoingBackwards() {
        assertThat(validator.isValidTransition(ProjectStatus.ANALISE_REALIZADA, ProjectStatus.EM_ANALISE)).isFalse();
        assertThat(validator.isValidTransition(ProjectStatus.EM_ANDAMENTO, ProjectStatus.INICIADO)).isFalse();
    }

    @DisplayName("Permite cancelar a partir de qualquer status não terminal")
    @ParameterizedTest
    @EnumSource(value = ProjectStatus.class,
            names = {"EM_ANALISE", "ANALISE_REALIZADA", "ANALISE_APROVADA", "INICIADO", "PLANEJADO", "EM_ANDAMENTO"})
    void allowsCancelFromNonTerminal(ProjectStatus from) {
        assertThat(validator.isValidTransition(from, ProjectStatus.CANCELADO)).isTrue();
    }

    @DisplayName("Não permite transição a partir de status terminal")
    @Test
    void blocksTransitionFromTerminal() {
        assertThat(validator.isValidTransition(ProjectStatus.ENCERRADO, ProjectStatus.CANCELADO)).isFalse();
        assertThat(validator.isValidTransition(ProjectStatus.ENCERRADO, ProjectStatus.EM_ANDAMENTO)).isFalse();
        assertThat(validator.isValidTransition(ProjectStatus.CANCELADO, ProjectStatus.EM_ANALISE)).isFalse();
    }

    @DisplayName("Não permite transição para o mesmo status nem com nulos")
    @Test
    void blocksSameStatusAndNulls() {
        assertThat(validator.isValidTransition(ProjectStatus.INICIADO, ProjectStatus.INICIADO)).isFalse();
        assertThat(validator.isValidTransition(null, ProjectStatus.INICIADO)).isFalse();
        assertThat(validator.isValidTransition(ProjectStatus.INICIADO, null)).isFalse();
    }

    @DisplayName("validate() lança exceção em transição inválida e não lança em transição válida")
    @Test
    void validateThrowsOnInvalid() {
        assertThatThrownBy(() -> validator.validate(ProjectStatus.EM_ANALISE, ProjectStatus.INICIADO))
                .isInstanceOf(InvalidStatusTransitionException.class);
        assertThatCode(() -> validator.validate(ProjectStatus.EM_ANALISE, ProjectStatus.ANALISE_REALIZADA))
                .doesNotThrowAnyException();
    }
}
