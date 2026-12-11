package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.ProjectCreateRequest;
import com.devconnect.DevConnect.dto.ProjectPatchRequest;
import com.devconnect.DevConnect.dto.ProjectResponse;
import com.devconnect.DevConnect.dto.ProjectUpdateRequest;

import java.util.List;

public interface ProjectService {

    List<ProjectResponse> getAllProjects();

    ProjectResponse getProjectById(Long projectId);

    List<ProjectResponse> getProjectsBySkill(String skill);

    List<ProjectResponse> getProjectsByDeveloperId(Long developerId);

    ProjectResponse createProject(ProjectCreateRequest request);

    ProjectResponse replaceProject(Long projectId, ProjectUpdateRequest request);

    ProjectResponse updateProject(Long projectId, ProjectPatchRequest request);
}
