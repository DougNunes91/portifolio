package com.portfolio.controller;

import com.portfolio.domain.enums.ProjectStatus;
import com.portfolio.dto.filter.ProjectFilter;
import com.portfolio.dto.request.MemberAllocationRequest;
import com.portfolio.dto.request.ProjectRequest;
import com.portfolio.dto.request.ProjectUpdateRequest;
import com.portfolio.dto.request.StatusChangeRequest;
import com.portfolio.dto.response.ProjectResponse;
import com.portfolio.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/projects")
@Tag(name = "Projetos", description = "Gerenciamento do ciclo de vida dos projetos do portfólio")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria um novo projeto (status inicial: em análise)")
    public ProjectResponse create(@Valid @RequestBody ProjectRequest request) {
        return projectService.create(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta um projeto por identificador")
    public ProjectResponse findById(@PathVariable Long id) {
        return projectService.findById(id);
    }

    @GetMapping
    @Operation(summary = "Lista projetos com filtros e paginação")
    public Page<ProjectResponse> list(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) ProjectStatus status,
            @RequestParam(required = false) Long managerId,
            @RequestParam(required = false) BigDecimal minBudget,
            @RequestParam(required = false) BigDecimal maxBudget,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDateTo,
            @ParameterObject @PageableDefault(size = 10, sort = "id") Pageable pageable) {

        ProjectFilter filter = new ProjectFilter(
                name, status, managerId, minBudget, maxBudget, startDateFrom, startDateTo);
        return projectService.list(filter, pageable);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza os dados de um projeto")
    public ProjectResponse update(@PathVariable Long id, @Valid @RequestBody ProjectUpdateRequest request) {
        return projectService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui um projeto (proibido para iniciado, em andamento e encerrado)")
    public void delete(@PathVariable Long id) {
        projectService.delete(id);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Altera o status do projeto respeitando a sequência lógica")
    public ProjectResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatusChangeRequest request) {
        return projectService.changeStatus(id, request.status());
    }

    @PostMapping("/{id}/members")
    @Operation(summary = "Aloca membros (apenas 'funcionário') ao projeto")
    public ProjectResponse allocateMembers(@PathVariable Long id, @Valid @RequestBody MemberAllocationRequest request) {
        return projectService.allocateMembers(id, request.memberIds());
    }

    @DeleteMapping("/{id}/members/{memberId}")
    @Operation(summary = "Remove um membro alocado do projeto")
    public ProjectResponse removeMember(@PathVariable Long id, @PathVariable Long memberId) {
        return projectService.removeMember(id, memberId);
    }

    /** Exposto apenas para documentação dos status disponíveis. */
    @GetMapping("/statuses")
    @Operation(summary = "Lista os status possíveis de um projeto")
    public List<ProjectStatus> statuses() {
        return List.of(ProjectStatus.values());
    }
}
