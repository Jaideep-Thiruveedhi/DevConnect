package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberResponseDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillService skillService;

    public ProjectServiceImpl(ProjectRepository projectRepository,
                              DeveloperRepository developerRepository,
                              SkillService skillService) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillService = skillService;
    }

    @Override
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public ProjectResponseDTO getProjectByID(Long projectId) {
        return toResponse(findProject(projectId));
    }

    @Override
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }

        return projectRepository.findProjectsBySkill(skill).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        findDeveloper(developerId);
        return projectRepository.findProjectsByDeveloperId(developerId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO addProject(CreateProjectRequestDTO requestDTO) {
        Developer owner = findDeveloper(requestDTO.getOwnerId());
        ensureUniqueTitle(requestDTO.getTitle(), owner.getDeveloperId(), null);

        Project project = new Project();
        project.setTitle(requestDTO.getTitle());
        project.setDescription(requestDTO.getDescription());
        project.setStatus(requestDTO.getStatus() == null ? ProjectStatus.OPEN : requestDTO.getStatus());
        project.setOwner(owner);
        project.setSkills(skillService.resolveSkills(requestDTO.getSkills()));
        applyMembers(project, requestDTO.getMembers(), owner);

        return toResponse(saveProject(project));
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO) {
        Project project = findProject(projectId);
        Developer owner = findDeveloper(requestDTO.getOwnerId());
        ensureUniqueTitle(requestDTO.getTitle(), owner.getDeveloperId(), projectId);

        project.setTitle(requestDTO.getTitle());
        project.setDescription(requestDTO.getDescription());
        project.setStatus(requestDTO.getStatus() == null ? ProjectStatus.OPEN : requestDTO.getStatus());
        project.setOwner(owner);
        project.setSkills(skillService.resolveSkills(requestDTO.getSkills()));
        applyMembers(project, requestDTO.getMembers(), owner);

        return toResponse(saveProject(project));
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO requestDTO) {
        Project project = findProject(projectId);
        Developer owner = requestDTO.getOwnerId() == null
                ? project.getOwner() : findDeveloper(requestDTO.getOwnerId());
        String title = requestDTO.getTitle() == null ? project.getTitle() : requestDTO.getTitle();
        ensureUniqueTitle(title, owner.getDeveloperId(), projectId);

        project.setTitle(title);
        project.setOwner(owner);
        if (requestDTO.getDescription() != null) {
            project.setDescription(requestDTO.getDescription());
        }
        if (requestDTO.getStatus() != null) {
            project.setStatus(requestDTO.getStatus());
        }
        if (requestDTO.getSkills() != null) {
            project.setSkills(skillService.resolveSkills(requestDTO.getSkills()));
        }
        if (requestDTO.getMembers() != null) {
            applyMembers(project, requestDTO.getMembers(), owner);
        } else if (requestDTO.getOwnerId() != null) {
            applyMembers(project, getCurrentNonOwnerMembers(project), owner);
        }

        return toResponse(saveProject(project));
    }

    private void applyMembers(Project project, List<ProjectMemberRequestDTO> memberRequests,
                              Developer owner) {
        Map<Long, MemberRole> desiredMembers = new LinkedHashMap<>();
        if (memberRequests != null) {
            for (ProjectMemberRequestDTO request : memberRequests) {
                if (request == null || request.getDeveloperId() == null) {
                    throw new BadRequestException("Each project member requires a developerId");
                }

                Long developerId = request.getDeveloperId();
                MemberRole role = request.getMemberRole() == null
                        ? MemberRole.CONTRIBUTOR : request.getMemberRole();
                if (developerId.equals(owner.getDeveloperId())) {
                    role = MemberRole.OWNER;
                } else if (role == MemberRole.OWNER) {
                    throw new BadRequestException("Only the project owner can have the OWNER role");
                }
                desiredMembers.putIfAbsent(developerId, role);
            }
        }
        desiredMembers.put(owner.getDeveloperId(), MemberRole.OWNER);

        project.getMembers().removeIf(member ->
                !desiredMembers.containsKey(member.getDeveloper().getDeveloperId()));

        Set<Long> retainedDeveloperIds = new HashSet<>();
        for (ProjectMember member : project.getMembers()) {
            Long developerId = member.getDeveloper().getDeveloperId();
            member.setMemberRole(desiredMembers.get(developerId));
            retainedDeveloperIds.add(developerId);
        }

        for (Map.Entry<Long, MemberRole> entry : desiredMembers.entrySet()) {
            if (retainedDeveloperIds.contains(entry.getKey())) {
                continue;
            }

            ProjectMember member = new ProjectMember();
            member.setDeveloper(findDeveloper(entry.getKey()));
            member.setMemberRole(entry.getValue());
            project.addMember(member);
        }
    }

    private List<ProjectMemberRequestDTO> getCurrentNonOwnerMembers(Project project) {
        List<ProjectMemberRequestDTO> requests = new ArrayList<>();
        for (ProjectMember member : project.getMembers()) {
            if (member.getMemberRole() == MemberRole.OWNER) {
                continue;
            }

            ProjectMemberRequestDTO request = new ProjectMemberRequestDTO();
            request.setDeveloperId(member.getDeveloper().getDeveloperId());
            request.setMemberRole(member.getMemberRole());
            requests.add(request);
        }
        return requests;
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

    private void ensureUniqueTitle(String title, Long ownerId, Long projectId) {
        boolean duplicate = projectId == null
                ? projectRepository.existsByTitleIgnoreCaseAndOwner_DeveloperId(title, ownerId)
                : projectRepository.existsByTitleIgnoreCaseAndOwner_DeveloperIdAndProjectIdNot(
                        title, ownerId, projectId);
        if (duplicate) {
            throw new DuplicateResourceException(
                    "A project with this title already exists for the owner");
        }
    }

    private Project saveProject(Project project) {
        try {
            return projectRepository.saveAndFlush(project);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateResourceException(
                    "A project with this title or membership already exists");
        }
    }

    private ProjectResponseDTO toResponse(Project project) {
        ProjectResponseDTO response = new ProjectResponseDTO();
        response.setProjectId(project.getProjectId());
        response.setTitle(project.getTitle());
        response.setDescription(project.getDescription());
        response.setStatus(project.getStatus());
        response.setOwnerId(project.getOwner().getDeveloperId());
        response.setSkills(skillService.getSkillResponses(project.getSkills()));
        response.setMembers(project.getMembers().stream()
                .map(member -> new ProjectMemberResponseDTO(
                        member.getDeveloper().getDeveloperId(),
                        member.getMemberRole(),
                        member.getJoinedAt()))
                .toList());
        response.setCreatedAt(project.getCreatedAt());
        response.setUpdatedAt(project.getUpdatedAt());
        return response;
    }
}
