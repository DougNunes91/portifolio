package com.portfolio.service.impl;

import com.portfolio.domain.entity.Project;
import com.portfolio.domain.enums.ProjectStatus;
import com.portfolio.dto.response.PortfolioReportResponse;
import com.portfolio.repository.ProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    @Mock
    private ProjectRepository projectRepository;

    private ReportServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ReportServiceImpl(projectRepository);
    }

    @Test
    @DisplayName("Gera o relatório consolidado do portfólio")
    void generatesPortfolioReport() {
        // countByStatus/sumBudgetByStatus são chamados para todos os status; aqui stubamos
        // apenas alguns (os demais retornam o default), por isso usamos lenient().
        lenient().when(projectRepository.countByStatus(ProjectStatus.EM_ANALISE)).thenReturn(2L);
        lenient().when(projectRepository.countByStatus(ProjectStatus.ENCERRADO)).thenReturn(1L);
        lenient().when(projectRepository.sumBudgetByStatus(ProjectStatus.EM_ANALISE)).thenReturn(new BigDecimal("100"));
        when(projectRepository.findByStatus(ProjectStatus.ENCERRADO)).thenReturn(List.of(
                closedProject(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 11)),  // 10 dias
                closedProject(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31)),  // 30 dias
                closedProject(LocalDate.of(2026, 1, 1), null)));                     // ignorado (sem data real)
        when(projectRepository.countDistinctAllocatedMembers()).thenReturn(4L);
        when(projectRepository.count()).thenReturn(3L);

        PortfolioReportResponse report = service.generateReport();

        assertThat(report.projectCountByStatus())
                .hasSize(ProjectStatus.values().length)
                .containsEntry("EM_ANALISE", 2L)
                .containsEntry("ENCERRADO", 1L);
        assertThat(report.totalBudgetByStatus()).containsEntry("EM_ANALISE", new BigDecimal("100"));
        assertThat(report.averageDurationDaysClosed()).isEqualTo(20.0);
        assertThat(report.totalUniqueAllocatedMembers()).isEqualTo(4L);
        assertThat(report.totalProjects()).isEqualTo(3L);
    }

    @Test
    @DisplayName("Duração média é nula quando não há projetos encerrados")
    void averageDurationNullWhenNoClosedProjects() {
        when(projectRepository.findByStatus(ProjectStatus.ENCERRADO)).thenReturn(List.of());
        when(projectRepository.countDistinctAllocatedMembers()).thenReturn(0L);
        when(projectRepository.count()).thenReturn(0L);

        PortfolioReportResponse report = service.generateReport();

        assertThat(report.averageDurationDaysClosed()).isNull();
        assertThat(report.totalProjects()).isZero();
    }

    private Project closedProject(LocalDate start, LocalDate actualEnd) {
        Project project = new Project();
        project.setName("Encerrado");
        project.setStartDate(start);
        project.setExpectedEndDate(start.plusMonths(2));
        project.setActualEndDate(actualEnd);
        project.setTotalBudget(new BigDecimal("1000"));
        project.setStatus(ProjectStatus.ENCERRADO);
        return project;
    }
}
