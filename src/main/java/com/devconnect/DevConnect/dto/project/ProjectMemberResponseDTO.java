package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;

import java.time.LocalDateTime;

public class ProjectMemberResponseDTO {

    private Long developerId;
    private MemberRole memberRole;
    private LocalDateTime joinedAt;

    public ProjectMemberResponseDTO() {
    }

    public ProjectMemberResponseDTO(Long developerId, MemberRole memberRole, LocalDateTime joinedAt) {
        this.developerId = developerId;
        this.memberRole = memberRole;
        this.joinedAt = joinedAt;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public MemberRole getMemberRole() {
        return memberRole;
    }

    public void setMemberRole(MemberRole memberRole) {
        this.memberRole = memberRole;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
}
