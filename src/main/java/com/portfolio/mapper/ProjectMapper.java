package com.portfolio.mapper;

import com.portfolio.domain.entity.Project;
import com.portfolio.domain.enums.RiskLevel;
import com.portfolio.dto.response.MemberResponse;
import com.portfolio.dto.response.ProjectResponse;
import org.springframework.stereotype.Component;

import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Conversão de {@link Project} para {@link ProjectResponse}. A classificação de
 * risco é fornecida pela camada de serviço (calculada dinamicamente).
 */
@Component
public class ProjectMapper {

    private final MemberMapper memberMapper;

    public ProjectMapper(MemberMapper memberMapper) {
        this.memberMapper = memberMapper;
    }

    public ProjectResponse toResponse(Project project, RiskLevel risk) {
        MemberResponse manager = project.getManager() != null
                ? memberMapper.toResponse(project.getManager())
                : null;

        List<MemberResponse> members = project.getMembers().stream()
                .map(memberMapper::toResponse)
                .toList();

        Long actualDurationDays = project.getActualEndDate() != null
                ? ChronoUnit.DAYS.between(project.getStartDate(), project.getActualEndDate())
                : null;

        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getStartDate(),
                project.getExpectedEndDate(),
                project.getActualEndDate(),
                project.getTotalBudget(),
                project.getDescription(),
                project.getStatus(),
                project.getStatus().getLabel(),
                risk,
                risk.getLabel(),
                manager,
                members,
                actualDurationDays);
    }
}
