package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.dto.skill.SkillRequestDTO;
import com.devconnect.DevConnect.model.ProjectStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class UpdateProjectRequestDTO {

    @NotBlank(message = "Project title is required and must not be blank")
    @Size(max = 150, message = "Project title must not exceed 150 characters")
    private String title;

    @NotBlank(message = "Project description is required and must not be blank")
    @Size(max = 2000, message = "Project description must not exceed 2000 characters")
    private String description;

    private ProjectStatus status;

    @NotNull(message = "Owner ID is required")
    private Long ownerId;

    private List<@Valid SkillRequestDTO> skills;

    private List<@Valid ProjectMemberRequestDTO> members;

    public UpdateProjectRequestDTO() {
    }

    public UpdateProjectRequestDTO(String title, String description, ProjectStatus status,
                                   Long ownerId, List<SkillRequestDTO> skills,
                                   List<ProjectMemberRequestDTO> members) {
        this.title = title;
        this.description = description;
        this.status = status;
        this.ownerId = ownerId;
        this.skills = skills;
        this.members = members;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public void setStatus(ProjectStatus status) {
        this.status = status;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public List<SkillRequestDTO> getSkills() {
        return skills;
    }

    public void setSkills(List<SkillRequestDTO> skills) {
        this.skills = skills;
    }

    public List<ProjectMemberRequestDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequestDTO> members) {
        this.members = members;
    }
}
