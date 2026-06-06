package com.portfolio.dto.response;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Relatório resumido do portfólio de projetos.
 *
 * @param projectCountByStatus      quantidade de projetos por status
 * @param totalBudgetByStatus       total orçado por status
 * @param averageDurationDaysClosed média de duração (em dias) dos projetos encerrados
 * @param totalUniqueAllocatedMembers total de membros únicos alocados em projetos
 * @param totalProjects             total geral de projetos
 */
public record PortfolioReportResponse(
        Map<String, Long> projectCountByStatus,
        Map<String, BigDecimal> totalBudgetByStatus,
        Double averageDurationDaysClosed,
        Long totalUniqueAllocatedMembers,
        Long totalProjects) {
}
