package com.devconnect.DevConnect.dto;

import java.util.List;

public record ProjectPatchRequest(
        String projectTitle,
        String description,
        List<String> skills,
        Long ownerId,
        String githubUrl,
        List<Long> memberIds
) {
}
