package com.devconnect.DevConnect.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ProjectResponse(
        Long projectId,
        String projectTitle,
        String description,
        List<String> skills,
        Long ownerId,
        String githubUrl,
        List<Long> memberIds,
        LocalDateTime createdAt
) {
}
