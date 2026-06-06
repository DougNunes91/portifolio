package com.portfolio.service;

import com.portfolio.domain.enums.ProjectStatus;
import com.portfolio.dto.filter.ProjectFilter;
import com.portfolio.dto.request.ProjectRequest;
import com.portfolio.dto.request.ProjectUpdateRequest;
import com.portfolio.dto.response.ProjectResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ProjectService {

    ProjectResponse create(ProjectRequest request);

    ProjectResponse update(Long id, ProjectUpdateRequest request);

    ProjectResponse findById(Long id);

    Page<ProjectResponse> list(ProjectFilter filter, Pageable pageable);

    void delete(Long id);

    ProjectResponse changeStatus(Long id, ProjectStatus newStatus);

    ProjectResponse allocateMembers(Long id, List<Long> memberIds);

    ProjectResponse removeMember(Long id, Long memberId);
}
