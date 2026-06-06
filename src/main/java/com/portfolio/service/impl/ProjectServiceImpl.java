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
import com.portfolio.exception.ResourceNotFoundException;
import com.portfolio.mapper.ProjectMapper;
import com.portfolio.repository.ProjectRepository;
import com.portfolio.repository.spec.ProjectSpecifications;
import com.portfolio.service.MemberService;
import com.portfolio.service.ProjectService;
import com.portfolio.service.risk.RiskCalculator;
import com.portfolio.service.status.StatusTransitionValidator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProjectServiceImpl implements ProjectService {

    static final int MAX_MEMBERS_PER_PROJECT = 10;
    static final int MAX_ACTIVE_ALLOCATIONS_PER_MEMBER = 3;
    static final Set<ProjectStatus> TERMINAL_STATUSES =
            EnumSet.of(ProjectStatus.ENCERRADO, ProjectStatus.CANCELADO);

    private final ProjectRepository projectRepository;
    private final MemberService memberService;
    private final RiskCalculator riskCalculator;
    private final StatusTransitionValidator statusTransitionValidator;
    private final ProjectMapper projectMapper;

    public ProjectServiceImpl(ProjectRepository projectRepository,
                              MemberService memberService,
                              RiskCalculator riskCalculator,
                              StatusTransitionValidator statusTransitionValidator,
                              ProjectMapper projectMapper) {
        this.projectRepository = projectRepository;
        this.memberService = memberService;
        this.riskCalculator = riskCalculator;
        this.statusTransitionValidator = statusTransitionValidator;
        this.projectMapper = projectMapper;
    }

    @Override
    @Transactional
    public ProjectResponse create(ProjectRequest request) {
        validateDates(request.startDate(), request.expectedEndDate());
        Member manager = memberService.requireMember(request.managerId());

        Project project = new Project();
        project.setName(request.name());
        project.setStartDate(request.startDate());
        project.setExpectedEndDate(request.expectedEndDate());
        project.setTotalBudget(request.totalBudget());
        project.setDescription(request.description());
        project.setManager(manager);
        project.setStatus(ProjectStatus.EM_ANALISE);

        return toResponse(projectRepository.save(project));
    }

    @Override
    @Transactional
    public ProjectResponse update(Long id, ProjectUpdateRequest request) {
        validateDates(request.startDate(), request.expectedEndDate());
        Project project = findEntity(id);
        Member manager = memberService.requireMember(request.managerId());

        project.setName(request.name());
        project.setStartDate(request.startDate());
        project.setExpectedEndDate(request.expectedEndDate());
        project.setTotalBudget(request.totalBudget());
        project.setDescription(request.description());
        project.setManager(manager);

        return toResponse(project);
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponse findById(Long id) {
        return toResponse(findEntity(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProjectResponse> list(ProjectFilter filter, Pageable pageable) {
        return projectRepository.findAll(ProjectSpecifications.fromFilter(filter), pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Project project = findEntity(id);
        if (project.getStatus().blocksDeletion()) {
            throw new BusinessException(
                    "Projetos com status '%s' não podem ser excluídos.".formatted(project.getStatus().getLabel()));
        }
        projectRepository.delete(project);
    }

    @Override
    @Transactional
    public ProjectResponse changeStatus(Long id, ProjectStatus newStatus) {
        Project project = findEntity(id);
        statusTransitionValidator.validate(project.getStatus(), newStatus);

        // Regra "mínimo 1 membro": um projeto só pode ser iniciado com ao menos 1 membro alocado.
        if (newStatus == ProjectStatus.INICIADO && project.getMembers().isEmpty()) {
            throw new BusinessException("O projeto deve ter no mínimo 1 membro alocado antes de ser iniciado.");
        }

        project.setStatus(newStatus);
        if (newStatus == ProjectStatus.ENCERRADO && project.getActualEndDate() == null) {
            project.setActualEndDate(LocalDate.now());
        }
        return toResponse(project);
    }

    @Override
    @Transactional
    public ProjectResponse allocateMembers(Long id, List<Long> memberIds) {
        Project project = findEntity(id);
        if (project.getStatus().isTerminal()) {
            throw new BusinessException(
                    "Não é possível alocar membros em um projeto com status '%s'.".formatted(project.getStatus().getLabel()));
        }

        Set<Long> alreadyAllocated = project.getMembers().stream()
                .map(Member::getExternalId)
                .collect(Collectors.toSet());

        // Apenas os identificadores realmente novos contam para o limite.
        List<Long> newMemberIds = memberIds.stream()
                .distinct()
                .filter(externalId -> !alreadyAllocated.contains(externalId))
                .toList();

        if (newMemberIds.isEmpty()) {
            return toResponse(project);
        }

        // Valida o limite máximo ANTES de qualquer escrita (validar-então-mutar / fail-fast).
        int resultingSize = project.getMembers().size() + newMemberIds.size();
        if (resultingSize > MAX_MEMBERS_PER_PROJECT) {
            throw new BusinessException(
                    "Um projeto pode ter no máximo %d membros alocados (a operação resultaria em %d)."
                            .formatted(MAX_MEMBERS_PER_PROJECT, resultingSize));
        }

        for (Long externalId : newMemberIds) {
            // requireEmployee garante a atribuição "funcionário" e importa a cópia local.
            Member member = memberService.requireEmployee(externalId);
            long activeAllocations = projectRepository.countActiveAllocations(
                    member.getExternalId(), TERMINAL_STATUSES, project.getId());
            if (activeAllocations >= MAX_ACTIVE_ALLOCATIONS_PER_MEMBER) {
                throw new BusinessException(
                        ("O membro %d já está alocado em %d projetos ativos e não pode ultrapassar %d "
                                + "alocações simultâneas.").formatted(
                                externalId, activeAllocations, MAX_ACTIVE_ALLOCATIONS_PER_MEMBER));
            }
            project.addMember(member);
        }

        return toResponse(project);
    }

    @Override
    @Transactional
    public ProjectResponse removeMember(Long id, Long memberId) {
        Project project = findEntity(id);
        Member member = project.getMembers().stream()
                .filter(m -> m.getExternalId().equals(memberId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "O membro %d não está alocado ao projeto %d.".formatted(memberId, id)));

        if (project.getMembers().size() == 1) {
            throw new BusinessException("O projeto deve manter no mínimo 1 membro alocado.");
        }

        project.removeMember(member);
        return toResponse(project);
    }

    private Project findEntity(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Projeto", id));
    }

    private void validateDates(LocalDate start, LocalDate expectedEnd) {
        if (start != null && expectedEnd != null && expectedEnd.isBefore(start)) {
            throw new BusinessException("A previsão de término não pode ser anterior à data de início.");
        }
    }

    private ProjectResponse toResponse(Project project) {
        RiskLevel risk = riskCalculator.calculate(
                project.getTotalBudget(), project.getStartDate(), project.getExpectedEndDate());
        return projectMapper.toResponse(project, risk);
    }
}
