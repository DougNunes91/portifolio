package com.portfolio.service.impl;

import com.portfolio.domain.entity.Member;
import com.portfolio.domain.entity.Project;
import com.portfolio.domain.enums.ProjectStatus;
import com.portfolio.domain.enums.RiskLevel;
import com.portfolio.dto.filter.ProjectFilter;
import com.portfolio.dto.request.ProjectRequest;
import com.portfolio.dto.request.ProjectUpdateRequest;
import com.portfolio.dto.response.ProjectResponse;
import com.portfolio.exception.BusinessException;
import com.portfolio.exception.InvalidStatusTransitionException;
import com.portfolio.exception.ResourceNotFoundException;
import com.portfolio.mapper.MemberMapper;
import com.portfolio.mapper.ProjectMapper;
import com.portfolio.repository.ProjectRepository;
import com.portfolio.service.MemberService;
import com.portfolio.service.risk.RiskCalculator;
import com.portfolio.service.status.StatusTransitionValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    private static final LocalDate START = LocalDate.of(2026, 1, 1);
    private static final LocalDate LOW_RISK_END = LocalDate.of(2026, 3, 1);
    private static final BigDecimal LOW_RISK_BUDGET = new BigDecimal("80000");

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private MemberService memberService;

    private ProjectServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ProjectServiceImpl(
                projectRepository,
                memberService,
                new RiskCalculator(),
                new StatusTransitionValidator(),
                new ProjectMapper(new MemberMapper()));
    }

    // ----------------------------------------------------------------- create

    @Test
    @DisplayName("create inicia o projeto em EM_ANALISE e calcula o risco")
    void createStartsInAnalysisAndComputesRisk() {
        when(memberService.requireMember(1L)).thenReturn(new Member(1L, "Ana", "gerente"));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectRequest request = new ProjectRequest(
                "Projeto X", START, LOW_RISK_END, LOW_RISK_BUDGET, "descrição", 1L);

        ProjectResponse response = service.create(request);

        assertThat(response.name()).isEqualTo("Projeto X");
        assertThat(response.status()).isEqualTo(ProjectStatus.EM_ANALISE);
        assertThat(response.risk()).isEqualTo(RiskLevel.BAIXO);
        assertThat(response.manager().id()).isEqualTo(1L);
        verify(projectRepository).save(any(Project.class));
    }

    @Test
    @DisplayName("create rejeita previsão de término anterior ao início")
    void createRejectsInvalidDates() {
        ProjectRequest request = new ProjectRequest(
                "Projeto X", LocalDate.of(2026, 3, 1), LocalDate.of(2026, 1, 1),
                LOW_RISK_BUDGET, null, 1L);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(BusinessException.class);

        verify(projectRepository, never()).save(any());
        verifyNoInteractions(memberService);
    }

    // ------------------------------------------------------------ find/update

    @Test
    @DisplayName("findById lança ResourceNotFound quando o projeto não existe")
    void findByIdNotFound() {
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("update altera os campos e recalcula o risco")
    void updateChangesFields() {
        Project existing = buildProject(ProjectStatus.EM_ANALISE);
        when(projectRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(memberService.requireMember(2L)).thenReturn(new Member(2L, "Novo", "gerente"));

        ProjectUpdateRequest request = new ProjectUpdateRequest(
                "Novo Nome", START, LocalDate.of(2026, 8, 1), new BigDecimal("600000"), "nova", 2L);

        ProjectResponse response = service.update(5L, request);

        assertThat(response.name()).isEqualTo("Novo Nome");
        assertThat(response.risk()).isEqualTo(RiskLevel.ALTO);
        assertThat(response.manager().id()).isEqualTo(2L);
    }

    // ----------------------------------------------------------------- delete

    @Test
    @DisplayName("delete remove projeto em status que permite exclusão")
    void deleteAllowedStatus() {
        Project project = buildProject(ProjectStatus.EM_ANALISE);
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        service.delete(5L);

        verify(projectRepository).delete(project);
    }

    @Test
    @DisplayName("delete é proibido para iniciado, em andamento e encerrado")
    void deleteBlockedStatuses() {
        for (ProjectStatus status : List.of(ProjectStatus.INICIADO, ProjectStatus.EM_ANDAMENTO, ProjectStatus.ENCERRADO)) {
            when(projectRepository.findById(1L)).thenReturn(Optional.of(buildProject(status)));
            assertThatThrownBy(() -> service.delete(1L))
                    .as("status %s deve bloquear exclusão", status)
                    .isInstanceOf(BusinessException.class);
        }
        verify(projectRepository, never()).delete(any(Project.class));
    }

    // ----------------------------------------------------------- changeStatus

    @Test
    @DisplayName("changeStatus avança uma etapa válida")
    void changeStatusValid() {
        Project project = buildProject(ProjectStatus.EM_ANALISE);
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        ProjectResponse response = service.changeStatus(5L, ProjectStatus.ANALISE_REALIZADA);

        assertThat(response.status()).isEqualTo(ProjectStatus.ANALISE_REALIZADA);
    }

    @Test
    @DisplayName("changeStatus para ENCERRADO define a data real de término")
    void changeStatusToClosedSetsActualEndDate() {
        Project project = buildProject(ProjectStatus.EM_ANDAMENTO);
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        ProjectResponse response = service.changeStatus(5L, ProjectStatus.ENCERRADO);

        assertThat(response.status()).isEqualTo(ProjectStatus.ENCERRADO);
        assertThat(response.actualEndDate()).isEqualTo(LocalDate.now());
        assertThat(project.getActualEndDate()).isEqualTo(LocalDate.now());
    }

    @Test
    @DisplayName("changeStatus bloqueia pular etapas")
    void changeStatusInvalidThrows() {
        Project project = buildProject(ProjectStatus.EM_ANALISE);
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> service.changeStatus(5L, ProjectStatus.INICIADO))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    @DisplayName("changeStatus para INICIADO exige ao menos 1 membro alocado (mínimo 1)")
    void changeStatusToStartedRequiresMember() {
        Project project = buildProject(ProjectStatus.ANALISE_APROVADA); // predecessor de INICIADO
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> service.changeStatus(5L, ProjectStatus.INICIADO))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("mínimo 1 membro");
    }

    @Test
    @DisplayName("changeStatus para INICIADO é permitido com ao menos 1 membro alocado")
    void changeStatusToStartedWithMember() {
        Project project = buildProject(ProjectStatus.ANALISE_APROVADA);
        project.addMember(new Member(2L, "Bruno", "funcionário"));
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        ProjectResponse response = service.changeStatus(5L, ProjectStatus.INICIADO);

        assertThat(response.status()).isEqualTo(ProjectStatus.INICIADO);
    }

    // -------------------------------------------------------- allocateMembers

    @Test
    @DisplayName("allocateMembers aloca funcionários respeitando os limites")
    void allocateMembersSuccess() {
        Project project = buildProject(ProjectStatus.EM_ANALISE);
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));
        when(memberService.requireEmployee(2L)).thenReturn(new Member(2L, "Bruno", "funcionário"));
        when(memberService.requireEmployee(3L)).thenReturn(new Member(3L, "Carla", "funcionário"));
        when(projectRepository.countActiveAllocations(any(), any(), any())).thenReturn(0L);

        ProjectResponse response = service.allocateMembers(5L, List.of(2L, 3L));

        assertThat(response.members()).hasSize(2);
        assertThat(project.getMembers()).hasSize(2);
    }

    @Test
    @DisplayName("allocateMembers rejeita ultrapassar 10 membros")
    void allocateMembersExceedsMax() {
        Project project = buildProject(ProjectStatus.EM_ANALISE);
        for (long i = 10; i < 19; i++) {
            project.addMember(new Member(i, "M" + i, "funcionário"));
        }
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        // Validação fail-fast: o limite é checado antes de resolver/importar os membros.
        assertThatThrownBy(() -> service.allocateMembers(5L, List.of(2L, 3L)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("máximo");
        verifyNoInteractions(memberService);
    }

    @Test
    @DisplayName("allocateMembers rejeita membro já em 3 projetos ativos")
    void allocateMembersExceedsActiveAllocations() {
        Project project = buildProject(ProjectStatus.EM_ANALISE);
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));
        when(memberService.requireEmployee(2L)).thenReturn(new Member(2L, "Bruno", "funcionário"));
        when(projectRepository.countActiveAllocations(any(), any(), any())).thenReturn(3L);

        assertThatThrownBy(() -> service.allocateMembers(5L, List.of(2L)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("alocado");
    }

    @Test
    @DisplayName("allocateMembers propaga a regra de 'funcionário' do MemberService")
    void allocateMembersPropagatesEmployeeRule() {
        Project project = buildProject(ProjectStatus.EM_ANALISE);
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));
        when(memberService.requireEmployee(7L))
                .thenThrow(new BusinessException("Apenas membros com a atribuição 'funcionário'..."));

        assertThatThrownBy(() -> service.allocateMembers(5L, List.of(7L)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("funcionário");
    }

    @Test
    @DisplayName("allocateMembers é proibido em projeto terminal")
    void allocateMembersTerminalProject() {
        Project project = buildProject(ProjectStatus.ENCERRADO);
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> service.allocateMembers(5L, List.of(2L)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("alocar");
        verifyNoInteractions(memberService);
    }

    // ----------------------------------------------------------- removeMember

    @Test
    @DisplayName("removeMember remove um membro alocado")
    void removeMemberSuccess() {
        Project project = buildProject(ProjectStatus.EM_ANALISE);
        project.addMember(new Member(2L, "Bruno", "funcionário"));
        project.addMember(new Member(3L, "Carla", "funcionário"));
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        ProjectResponse response = service.removeMember(5L, 2L);

        assertThat(response.members()).hasSize(1);
        assertThat(project.getMembers()).extracting(Member::getExternalId).containsExactly(3L);
    }

    @Test
    @DisplayName("removeMember bloqueia remover o último membro (mínimo 1)")
    void removeMemberBlocksLast() {
        Project project = buildProject(ProjectStatus.EM_ANALISE);
        project.addMember(new Member(2L, "Bruno", "funcionário"));
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> service.removeMember(5L, 2L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("mínimo 1");
    }

    @Test
    @DisplayName("removeMember lança ResourceNotFound quando o membro não está alocado")
    void removeMemberNotAllocated() {
        Project project = buildProject(ProjectStatus.EM_ANALISE);
        project.addMember(new Member(2L, "Bruno", "funcionário"));
        project.addMember(new Member(3L, "Carla", "funcionário"));
        when(projectRepository.findById(5L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> service.removeMember(5L, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ------------------------------------------------------------------- list

    @Test
    @DisplayName("list retorna página de projetos mapeados")
    @SuppressWarnings("unchecked")
    void listReturnsMappedPage() {
        Project project = buildProject(ProjectStatus.EM_ANALISE);
        Page<Project> page = new PageImpl<>(List.of(project));
        when(projectRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

        Page<ProjectResponse> result = service.list(
                new ProjectFilter(null, null, null, null, null, null, null),
                PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).risk()).isNotNull();
    }

    // ---------------------------------------------------------------- helpers

    private Project buildProject(ProjectStatus status) {
        Project project = new Project();
        project.setName("Projeto");
        project.setStartDate(START);
        project.setExpectedEndDate(LOW_RISK_END);
        project.setTotalBudget(LOW_RISK_BUDGET);
        project.setStatus(status);
        project.setManager(new Member(1L, "Ana", "gerente"));
        return project;
    }
}
