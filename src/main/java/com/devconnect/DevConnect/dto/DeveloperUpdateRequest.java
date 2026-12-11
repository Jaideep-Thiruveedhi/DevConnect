package com.devconnect.DevConnect.dto;

import java.util.List;

public record DeveloperUpdateRequest(
        String name,
        String email,
        String phoneNumber,
        String bio,
        List<String> skills,
        String linkedInUrl,
        String githubUrl
) {
}
