package com.portfolio.repository;

import com.portfolio.domain.entity.Member;
import com.portfolio.domain.entity.Project;
import com.portfolio.domain.enums.ProjectStatus;
import com.portfolio.dto.filter.ProjectFilter;
import com.portfolio.repository.spec.ProjectSpecifications;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes de persistência (banco H2) que validam as consultas JPQL customizadas e
 * as {@link ProjectSpecifications} de filtro contra um banco real.
 */
@DataJpaTest
class ProjectRepositoryTest {

    private static final Set<ProjectStatus> TERMINAL =
            EnumSet.of(ProjectStatus.ENCERRADO, ProjectStatus.CANCELADO);

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Test
    @DisplayName("countByStatus e sumBudgetByStatus agregam corretamente")
    void countAndSumByStatus() {
        Member manager = saveMember(1L, "Ana", "gerente");
        saveProject("A", ProjectStatus.EM_ANALISE, new BigDecimal("100.00"), manager);
        saveProject("B", ProjectStatus.EM_ANALISE, new BigDecimal("200.00"), manager);
        saveProject("C", ProjectStatus.ENCERRADO, new BigDecimal("500.00"), manager);

        assertThat(projectRepository.countByStatus(ProjectStatus.EM_ANALISE)).isEqualTo(2);
        assertThat(projectRepository.sumBudgetByStatus(ProjectStatus.EM_ANALISE))
                .isEqualByComparingTo("300.00");
        assertThat(projectRepository.countByStatus(ProjectStatus.CANCELADO)).isZero();
        assertThat(projectRepository.sumBudgetByStatus(ProjectStatus.CANCELADO))
                .isEqualByComparingTo("0");
    }

    @Test
    @DisplayName("countDistinctAllocatedMembers conta membros únicos entre projetos")
    void countDistinctAllocatedMembers() {
        Member manager = saveMember(1L, "Ana", "gerente");
        Member m1 = saveMember(2L, "Bruno", "funcionário");
        Member m2 = saveMember(3L, "Carla", "funcionário");
        Member m3 = saveMember(4L, "Diego", "funcionário");

        Project a = saveProject("A", ProjectStatus.EM_ANDAMENTO, new BigDecimal("100"), manager);
        a.addMember(m1);
        a.addMember(m2);
        Project b = saveProject("B", ProjectStatus.INICIADO, new BigDecimal("100"), manager);
        b.addMember(m2);
        b.addMember(m3);
        projectRepository.saveAll(List.of(a, b));

        assertThat(projectRepository.countDistinctAllocatedMembers()).isEqualTo(3);
    }

    @Test
    @DisplayName("countActiveAllocations ignora projetos terminais e o projeto excluído")
    void countActiveAllocations() {
        Member manager = saveMember(1L, "Ana", "gerente");
        Member m = saveMember(2L, "Bruno", "funcionário");

        Project active1 = saveProject("Ativo1", ProjectStatus.EM_ANDAMENTO, new BigDecimal("100"), manager);
        Project active2 = saveProject("Ativo2", ProjectStatus.INICIADO, new BigDecimal("100"), manager);
        Project closed = saveProject("Encerrado", ProjectStatus.ENCERRADO, new BigDecimal("100"), manager);
        active1.addMember(m);
        active2.addMember(m);
        closed.addMember(m);
        projectRepository.saveAll(List.of(active1, active2, closed));

        // Sem exclusão real (id inexistente): conta apenas os 2 projetos ativos.
        assertThat(projectRepository.countActiveAllocations(2L, TERMINAL, -1L)).isEqualTo(2);
        // Excluindo um dos ativos: resta 1.
        assertThat(projectRepository.countActiveAllocations(2L, TERMINAL, active1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Filtra projetos por nome, status, gerente, orçamento e período")
    void filtersProjects() {
        Member manager1 = saveMember(1L, "Ana", "gerente");
        Member manager2 = saveMember(9L, "Otto", "gerente");

        Project erp = saveProject("Modernização ERP", ProjectStatus.EM_ANALISE, new BigDecimal("150000"), manager1,
                LocalDate.of(2026, 1, 10));
        saveProject("Portal Cliente", ProjectStatus.EM_ANDAMENTO, new BigDecimal("80000"), manager2,
                LocalDate.of(2026, 5, 20));

        var byName = projectRepository.findAll(
                ProjectSpecifications.fromFilter(filter().name("erp").build()), PageRequest.of(0, 10));
        assertThat(byName).hasSize(1);
        assertThat(byName.getContent().get(0).getName()).isEqualTo("Modernização ERP");

        var byStatus = projectRepository.findAll(
                ProjectSpecifications.fromFilter(filter().status(ProjectStatus.EM_ANDAMENTO).build()),
                PageRequest.of(0, 10));
        assertThat(byStatus).hasSize(1);

        var byManager = projectRepository.findAll(
                ProjectSpecifications.fromFilter(filter().managerId(1L).build()), PageRequest.of(0, 10));
        assertThat(byManager).hasSize(1);
        assertThat(byManager.getContent().get(0).getId()).isEqualTo(erp.getId());

        var byBudget = projectRepository.findAll(
                ProjectSpecifications.fromFilter(filter().minBudget(new BigDecimal("100000")).build()),
                PageRequest.of(0, 10));
        assertThat(byBudget).hasSize(1);

        var byPeriod = projectRepository.findAll(
                ProjectSpecifications.fromFilter(filter()
                        .startDateFrom(LocalDate.of(2026, 5, 1))
                        .startDateTo(LocalDate.of(2026, 6, 1))
                        .build()),
                PageRequest.of(0, 10));
        assertThat(byPeriod).hasSize(1);
        assertThat(byPeriod.getContent().get(0).getName()).isEqualTo("Portal Cliente");
    }

    // ---------------------------------------------------------------- helpers

    private Member saveMember(Long externalId, String name, String attribution) {
        return memberRepository.save(new Member(externalId, name, attribution));
    }

    private Project saveProject(String name, ProjectStatus status, BigDecimal budget, Member manager) {
        return saveProject(name, status, budget, manager, LocalDate.of(2026, 1, 1));
    }

    private Project saveProject(String name, ProjectStatus status, BigDecimal budget, Member manager, LocalDate start) {
        Project project = new Project();
        project.setName(name);
        project.setStartDate(start);
        project.setExpectedEndDate(start.plusMonths(2));
        project.setTotalBudget(budget);
        project.setStatus(status);
        project.setManager(manager);
        return projectRepository.save(project);
    }

    private static FilterBuilder filter() {
        return new FilterBuilder();
    }

    /** Pequeno builder para montar {@link ProjectFilter} legível nos testes. */
    private static final class FilterBuilder {
        private String name;
        private ProjectStatus status;
        private Long managerId;
        private BigDecimal minBudget;
        private BigDecimal maxBudget;
        private LocalDate startDateFrom;
        private LocalDate startDateTo;

        FilterBuilder name(String v) { this.name = v; return this; }
        FilterBuilder status(ProjectStatus v) { this.status = v; return this; }
        FilterBuilder managerId(Long v) { this.managerId = v; return this; }
        FilterBuilder minBudget(BigDecimal v) { this.minBudget = v; return this; }
        FilterBuilder startDateFrom(LocalDate v) { this.startDateFrom = v; return this; }
        FilterBuilder startDateTo(LocalDate v) { this.startDateTo = v; return this; }

        ProjectFilter build() {
            return new ProjectFilter(name, status, managerId, minBudget, maxBudget, startDateFrom, startDateTo);
        }
    }
}
