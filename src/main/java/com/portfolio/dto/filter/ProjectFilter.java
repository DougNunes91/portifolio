package com.portfolio.dto.filter;

import com.portfolio.domain.enums.ProjectStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Critérios opcionais de filtro para a listagem paginada de projetos.
 * Campos nulos são ignorados na composição da consulta.
 */
public record ProjectFilter(
        String name,
        ProjectStatus status,
        Long managerId,
        BigDecimal minBudget,
        BigDecimal maxBudget,
        LocalDate startDateFrom,
        LocalDate startDateTo) {
}
