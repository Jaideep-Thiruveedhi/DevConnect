package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.DeveloperCreateRequest;
import com.devconnect.DevConnect.dto.DeveloperPatchRequest;
import com.devconnect.DevConnect.dto.DeveloperResponse;
import com.devconnect.DevConnect.dto.DeveloperUpdateRequest;

import java.util.List;

public interface DeveloperService {

    List<DeveloperResponse> getAllDevelopers();

    DeveloperResponse getDeveloperById(Long developerId);

    List<DeveloperResponse> getDevelopersBySkill(String skill);

    DeveloperResponse createDeveloper(DeveloperCreateRequest request);

    DeveloperResponse replaceDeveloper(Long developerId, DeveloperUpdateRequest request);

    DeveloperResponse updateDeveloper(Long developerId, DeveloperPatchRequest request);
}
