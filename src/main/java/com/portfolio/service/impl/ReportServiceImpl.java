package com.portfolio.service.impl;

import com.portfolio.domain.entity.Project;
import com.portfolio.domain.enums.ProjectStatus;
import com.portfolio.dto.response.PortfolioReportResponse;
import com.portfolio.repository.ProjectRepository;
import com.portfolio.service.ReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

@Service
public class ReportServiceImpl implements ReportService {

    private final ProjectRepository projectRepository;

    public ReportServiceImpl(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PortfolioReportResponse generateReport() {
        Map<String, Long> countByStatus = new LinkedHashMap<>();
        Map<String, BigDecimal> budgetByStatus = new LinkedHashMap<>();

        for (ProjectStatus status : ProjectStatus.values()) {
            countByStatus.put(status.name(), projectRepository.countByStatus(status));
            budgetByStatus.put(status.name(), projectRepository.sumBudgetByStatus(status));
        }

        return new PortfolioReportResponse(
                countByStatus,
                budgetByStatus,
                averageDurationOfClosedProjects(),
                projectRepository.countDistinctAllocatedMembers(),
                projectRepository.count());
    }

    /**
     * Média de duração (em dias) dos projetos encerrados, considerando o
     * intervalo entre a data de início e a data real de término.
     * Retorna {@code null} quando não há projetos encerrados.
     */
    private Double averageDurationOfClosedProjects() {
        List<Project> closedProjects = projectRepository.findByStatus(ProjectStatus.ENCERRADO);
        OptionalDouble average = closedProjects.stream()
                .filter(project -> project.getActualEndDate() != null)
                .mapToLong(project -> ChronoUnit.DAYS.between(project.getStartDate(), project.getActualEndDate()))
                .average();
        return average.isPresent() ? average.getAsDouble() : null;
    }
}
