package com.portfolio.repository;

import com.portfolio.domain.entity.Project;
import com.portfolio.domain.enums.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long>, JpaSpecificationExecutor<Project> {

    long countByStatus(ProjectStatus status);

    List<Project> findByStatus(ProjectStatus status);

    @Query("select coalesce(sum(p.totalBudget), 0) from Project p where p.status = :status")
    BigDecimal sumBudgetByStatus(@Param("status") ProjectStatus status);

    @Query("select count(distinct m.id) from Project p join p.members m")
    long countDistinctAllocatedMembers();

    /**
     * Conta em quantos projetos "ativos" (status fora da lista de terminais) um
     * membro está alocado, desconsiderando o projeto informado.
     */
    @Query("select count(p) from Project p join p.members m "
            + "where m.externalId = :externalId "
            + "and p.status not in :terminalStatuses "
            + "and p.id <> :excludeProjectId")
    long countActiveAllocations(@Param("externalId") Long externalId,
                                @Param("terminalStatuses") Collection<ProjectStatus> terminalStatuses,
                                @Param("excludeProjectId") Long excludeProjectId);
}
