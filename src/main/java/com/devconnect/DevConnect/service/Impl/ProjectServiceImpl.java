package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.ProjectCreateRequest;
import com.devconnect.DevConnect.dto.ProjectPatchRequest;
import com.devconnect.DevConnect.dto.ProjectResponse;
import com.devconnect.DevConnect.dto.ProjectUpdateRequest;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;

    public ProjectServiceImpl(ProjectRepository projectRepository,
                              DeveloperRepository developerRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
    }

    @Override
    public List<ProjectResponse> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public ProjectResponse getProjectById(Long projectId) {
        return toResponse(findProject(projectId));
    }

    @Override
    public List<ProjectResponse> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }

        return projectRepository.getProjectsBySkill(skill).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public List<ProjectResponse> getProjectsByDeveloperId(Long developerId) {
        findDeveloper(developerId);
        return projectRepository.getProjectsByDeveloperId(developerId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponse createProject(ProjectCreateRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }

        validateRequiredFields(request.projectTitle(), request.ownerId());
        Developer owner = findDeveloper(request.ownerId());
        Set<Developer> members = resolveMembers(request.memberIds());
        ensureUniqueTitle(request.projectTitle(), owner.getDeveloperId(), null);

        Project project = new Project();
        project.setProjectTitle(request.projectTitle());
        project.setDescription(request.description());
        project.setSkills(cleanSkills(request.skills()));
        project.setOwner(owner);
        project.setGithubUrl(request.githubUrl());
        project.setMembers(members);

        validateFieldLengths(project);
        return toResponse(saveProject(project));
    }

    @Override
    @Transactional
    public ProjectResponse replaceProject(Long projectId, ProjectUpdateRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }

        validateRequiredFields(request.projectTitle(), request.ownerId());
        Project project = findProject(projectId);
        Developer owner = findDeveloper(request.ownerId());
        Set<Developer> members = resolveMembers(request.memberIds());
        ensureUniqueTitle(request.projectTitle(), owner.getDeveloperId(), projectId);

        project.setProjectTitle(request.projectTitle());
        project.setDescription(request.description());
        project.setSkills(cleanSkills(request.skills()));
        project.setOwner(owner);
        project.setGithubUrl(request.githubUrl());
        project.setMembers(members);

        validateFieldLengths(project);
        return toResponse(saveProject(project));
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long projectId, ProjectPatchRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }

        Project project = findProject(projectId);
        String projectTitle = request.projectTitle() == null
                ? project.getProjectTitle() : request.projectTitle();
        requireText(projectTitle, "projectTitle");

        Developer owner = request.ownerId() == null
                ? project.getOwner() : findDeveloper(request.ownerId());
        ensureUniqueTitle(projectTitle, owner.getDeveloperId(), projectId);

        project.setProjectTitle(projectTitle);
        project.setOwner(owner);

        if (request.description() != null) {
            project.setDescription(request.description());
        }
        if (request.skills() != null) {
            project.setSkills(cleanSkills(request.skills()));
        }
        if (request.githubUrl() != null) {
            project.setGithubUrl(request.githubUrl());
        }
        if (request.memberIds() != null) {
            project.setMembers(resolveMembers(request.memberIds()));
        }

        validateFieldLengths(project);
        return toResponse(saveProject(project));
    }

    private Project findProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Project not found with id " + projectId));
    }

    private Developer findDeveloper(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Developer not found with id " + developerId));
    }

    private Set<Developer> resolveMembers(List<Long> memberIds) {
        if (memberIds == null) {
            return new LinkedHashSet<>();
        }
        if (memberIds.contains(null)) {
            throw new BadRequestException("memberIds cannot contain null");
        }

        Set<Long> uniqueIds = new LinkedHashSet<>(memberIds);
        Map<Long, Developer> developersById = developerRepository.findAllById(uniqueIds).stream()
                .collect(Collectors.toMap(Developer::getDeveloperId, Function.identity()));

        uniqueIds.stream()
                .filter(id -> !developersById.containsKey(id))
                .findFirst()
                .ifPresent(id -> {
                    throw new ResourceNotFoundException("Developer not found with id " + id);
                });

        return uniqueIds.stream()
                .map(developersById::get)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private void validateRequiredFields(String projectTitle, Long ownerId) {
        requireText(projectTitle, "projectTitle");
        if (ownerId == null) {
            throw new BadRequestException("ownerId is required");
        }
    }

    private void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " is required");
        }
    }

    private Project saveProject(Project project) {
        try {
            return projectRepository.saveAndFlush(project);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateResourceException(
                    "A project with this title already exists for the owner");
        }
    }

    private void validateFieldLengths(Project project) {
        requireMaxLength(project.getProjectTitle(), 255, "projectTitle");
        requireMaxLength(project.getDescription(), 2000, "description");
        requireMaxLength(project.getGithubUrl(), 255, "githubUrl");
        project.getSkills().forEach(skill -> requireMaxLength(skill, 255, "skills"));
    }

    private void requireMaxLength(String value, int maximumLength, String fieldName) {
        if (value != null && value.length() > maximumLength) {
            throw new BadRequestException(
                    fieldName + " must not exceed " + maximumLength + " characters");
        }
    }

    private void ensureUniqueTitle(String projectTitle, Long ownerId, Long projectId) {
        boolean duplicate = projectId == null
                ? projectRepository.existsByProjectTitleIgnoreCaseAndOwner_DeveloperId(projectTitle, ownerId)
                : projectRepository.existsByProjectTitleIgnoreCaseAndOwner_DeveloperIdAndProjectIdNot(
                        projectTitle, ownerId, projectId);

        if (duplicate) {
            throw new DuplicateResourceException(
                    "A project with this title already exists for the owner");
        }
    }

    private List<String> cleanSkills(List<String> skills) {
        if (skills == null) {
            return new ArrayList<>();
        }

        return skills.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(skill -> !skill.isEmpty())
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private ProjectResponse toResponse(Project project) {
        List<Long> memberIds = project.getMembers().stream()
                .map(Developer::getDeveloperId)
                .sorted(Comparator.naturalOrder())
                .toList();

        return new ProjectResponse(
                project.getProjectId(),
                project.getProjectTitle(),
                project.getDescription(),
                new ArrayList<>(project.getSkills()),
                project.getOwner().getDeveloperId(),
                project.getGithubUrl(),
                memberIds,
                project.getCreatedAt()
        );
    }
}
