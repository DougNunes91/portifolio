package com.portfolio.dto.response;

import com.portfolio.domain.enums.ProjectStatus;
import com.portfolio.domain.enums.RiskLevel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Representação completa de um projeto exposta pela API, incluindo a
 * classificação de risco calculada dinamicamente.
 */
public record ProjectResponse(
        Long id,
        String name,
        LocalDate startDate,
        LocalDate expectedEndDate,
        LocalDate actualEndDate,
        BigDecimal totalBudget,
        String description,
        ProjectStatus status,
        String statusLabel,
        RiskLevel risk,
        String riskLabel,
        MemberResponse manager,
        List<MemberResponse> members,
        Long actualDurationDays) {
}
