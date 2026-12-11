package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.DeveloperCreateRequest;
import com.devconnect.DevConnect.dto.DeveloperPatchRequest;
import com.devconnect.DevConnect.dto.DeveloperResponse;
import com.devconnect.DevConnect.dto.DeveloperUpdateRequest;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository) {
        this.developerRepository = developerRepository;
    }

    @Override
    public List<DeveloperResponse> getAllDevelopers() {
        return developerRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public DeveloperResponse getDeveloperById(Long developerId) {
        return toResponse(findDeveloper(developerId));
    }

    @Override
    public List<DeveloperResponse> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }

        return developerRepository.getDeveloperBySkill(skill).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponse createDeveloper(DeveloperCreateRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }

        validateRequiredFields(request.name(), request.email(), request.phoneNumber(), request.bio());
        ensureUniqueEmailAndPhone(request.email(), request.phoneNumber(), null);

        Developer developer = new Developer();
        developer.setName(request.name());
        developer.setEmail(request.email());
        developer.setPhoneNumber(request.phoneNumber());
        developer.setBio(request.bio());
        developer.setSkills(cleanSkills(request.skills()));
        developer.setLinkedInUrl(request.linkedInUrl());
        developer.setGithubUrl(request.githubUrl());

        validateFieldLengths(developer);
        return toResponse(saveDeveloper(developer));
    }

    @Override
    @Transactional
    public DeveloperResponse replaceDeveloper(Long developerId, DeveloperUpdateRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }

        validateRequiredFields(request.name(), request.email(), request.phoneNumber(), request.bio());
        Developer developer = findDeveloper(developerId);
        ensureUniqueEmailAndPhone(request.email(), request.phoneNumber(), developerId);

        developer.setName(request.name());
        developer.setEmail(request.email());
        developer.setPhoneNumber(request.phoneNumber());
        developer.setBio(request.bio());
        developer.setSkills(cleanSkills(request.skills()));
        developer.setLinkedInUrl(request.linkedInUrl());
        developer.setGithubUrl(request.githubUrl());

        validateFieldLengths(developer);
        return toResponse(saveDeveloper(developer));
    }

    @Override
    @Transactional
    public DeveloperResponse updateDeveloper(Long developerId, DeveloperPatchRequest request) {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }

        Developer developer = findDeveloper(developerId);

        if (request.name() != null) {
            requireText(request.name(), "name");
            developer.setName(request.name());
        }
        if (request.email() != null) {
            requireText(request.email(), "email");
            developer.setEmail(request.email());
        }
        if (request.phoneNumber() != null) {
            requireText(request.phoneNumber(), "phoneNumber");
            developer.setPhoneNumber(request.phoneNumber());
        }
        if (request.bio() != null) {
            requireText(request.bio(), "bio");
            developer.setBio(request.bio());
        }
        if (request.skills() != null) {
            developer.setSkills(cleanSkills(request.skills()));
        }
        if (request.linkedInUrl() != null) {
            developer.setLinkedInUrl(request.linkedInUrl());
        }
        if (request.githubUrl() != null) {
            developer.setGithubUrl(request.githubUrl());
        }

        ensureUniqueEmailAndPhone(developer.getEmail(), developer.getPhoneNumber(), developerId);
        validateFieldLengths(developer);
        return toResponse(saveDeveloper(developer));
    }

    private Developer findDeveloper(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Developer not found with id " + developerId));
    }

    private void validateRequiredFields(String name, String email, String phoneNumber, String bio) {
        requireText(name, "name");
        requireText(email, "email");
        requireText(phoneNumber, "phoneNumber");
        requireText(bio, "bio");
    }

    private void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " is required");
        }
    }

    private void ensureUniqueEmailAndPhone(String email, String phoneNumber, Long developerId) {
        developerRepository.findByEmail(email)
                .filter(existing -> isOtherDeveloper(existing, developerId))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Email is already in use");
                });

        developerRepository.findByPhoneNumber(phoneNumber)
                .filter(existing -> isOtherDeveloper(existing, developerId))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Phone number is already in use");
                });
    }

    private boolean isOtherDeveloper(Developer existing, Long developerId) {
        return developerId == null || !existing.getDeveloperId().equals(developerId);
    }

    private Developer saveDeveloper(Developer developer) {
        try {
            return developerRepository.saveAndFlush(developer);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateResourceException("Email or phone number is already in use");
        }
    }

    private void validateFieldLengths(Developer developer) {
        requireMaxLength(developer.getName(), 255, "name");
        requireMaxLength(developer.getEmail(), 255, "email");
        requireMaxLength(developer.getPhoneNumber(), 255, "phoneNumber");
        requireMaxLength(developer.getBio(), 2000, "bio");
        requireMaxLength(developer.getLinkedInUrl(), 255, "linkedInUrl");
        requireMaxLength(developer.getGithubUrl(), 255, "githubUrl");
        developer.getSkills().forEach(skill -> requireMaxLength(skill, 255, "skills"));
    }

    private void requireMaxLength(String value, int maximumLength, String fieldName) {
        if (value != null && value.length() > maximumLength) {
            throw new BadRequestException(
                    fieldName + " must not exceed " + maximumLength + " characters");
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

    private DeveloperResponse toResponse(Developer developer) {
        return new DeveloperResponse(
                developer.getDeveloperId(),
                developer.getName(),
                developer.getEmail(),
                developer.getPhoneNumber(),
                developer.getBio(),
                new ArrayList<>(developer.getSkills()),
                developer.getLinkedInUrl(),
                developer.getGithubUrl(),
                developer.getCreatedAt(),
                developer.getUpdatedAt()
        );
    }
}
