package com.portfolio.repository.spec;

import com.portfolio.domain.entity.Project;
import com.portfolio.dto.filter.ProjectFilter;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Constrói dinamicamente as {@link Specification} de filtragem de projetos a
 * partir de um {@link ProjectFilter}. Campos nulos são ignorados.
 */
public final class ProjectSpecifications {

    private ProjectSpecifications() {
    }

    public static Specification<Project> fromFilter(ProjectFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter.name() != null && !filter.name().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("name")),
                        "%" + filter.name().toLowerCase() + "%"));
            }
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.managerId() != null) {
                predicates.add(cb.equal(
                        root.join("manager", JoinType.LEFT).get("externalId"),
                        filter.managerId()));
            }
            if (filter.minBudget() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("totalBudget"), filter.minBudget()));
            }
            if (filter.maxBudget() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("totalBudget"), filter.maxBudget()));
            }
            if (filter.startDateFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startDate"), filter.startDateFrom()));
            }
            if (filter.startDateTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("startDate"), filter.startDateTo()));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
