package com.devconnect.DevConnect.dto;

import java.time.LocalDateTime;
import java.util.List;

public record DeveloperResponse(
        Long developerId,
        String name,
        String email,
        String phoneNumber,
        String bio,
        List<String> skills,
        String linkedInUrl,
        String githubUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
