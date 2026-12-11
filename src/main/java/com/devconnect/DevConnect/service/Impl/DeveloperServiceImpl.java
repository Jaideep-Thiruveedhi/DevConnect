package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillService skillService;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillService skillService) {
        this.developerRepository = developerRepository;
        this.skillService = skillService;
    }

    @Override
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        return toResponse(findDeveloper(developerId));
    }

    @Override
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }

        return developerRepository.findDevelopersBySkill(skill).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO) {
        ensureUniqueFields(requestDTO.getEmail(), requestDTO.getPhoneNumber(),
                requestDTO.getGitHubUrl(), requestDTO.getLinkedInUrl(), null);

        Developer developer = new Developer();
        developer.setName(requestDTO.getName());
        developer.setEmail(requestDTO.getEmail());
        developer.setPhoneNumber(requestDTO.getPhoneNumber());
        developer.setBio(requestDTO.getBio());
        developer.setCity(requestDTO.getCity());
        developer.setYearsOfExperience(requestDTO.getYearsOfExperience().doubleValue());
        developer.setGithubInURL(requestDTO.getGitHubUrl());
        developer.setLinkedInURL(requestDTO.getLinkedInUrl());
        developer.setSkills(skillService.resolveSkills(requestDTO.getSkills()));

        return toResponse(saveDeveloper(developer));
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO) {
        Developer developer = findDeveloper(developerId);
        ensureUniqueFields(requestDTO.getEmail(), requestDTO.getPhoneNumber(),
                requestDTO.getGitHubUrl(), requestDTO.getLinkedInUrl(), developerId);

        developer.setName(requestDTO.getName());
        developer.setEmail(requestDTO.getEmail());
        developer.setPhoneNumber(requestDTO.getPhoneNumber());
        developer.setBio(requestDTO.getBio());
        developer.setCity(requestDTO.getCity());
        developer.setYearsOfExperience(requestDTO.getYearsOfExperience().doubleValue());
        developer.setGithubInURL(requestDTO.getGitHubUrl());
        developer.setLinkedInURL(requestDTO.getLinkedInUrl());
        developer.setSkills(skillService.resolveSkills(requestDTO.getSkills()));

        return toResponse(saveDeveloper(developer));
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO) {
        Developer developer = findDeveloper(developerId);

        if (requestDTO.getName() != null) {
            developer.setName(requestDTO.getName());
        }
        if (requestDTO.getEmail() != null) {
            developer.setEmail(requestDTO.getEmail());
        }
        if (requestDTO.getPhoneNumber() != null) {
            developer.setPhoneNumber(requestDTO.getPhoneNumber());
        }
        if (requestDTO.getBio() != null) {
            developer.setBio(requestDTO.getBio());
        }
        if (requestDTO.getCity() != null) {
            developer.setCity(requestDTO.getCity());
        }
        if (requestDTO.getYearsOfExperience() != null) {
            developer.setYearsOfExperience(requestDTO.getYearsOfExperience().doubleValue());
        }
        if (requestDTO.getGitHubUrl() != null) {
            developer.setGithubInURL(requestDTO.getGitHubUrl());
        }
        if (requestDTO.getLinkedInUrl() != null) {
            developer.setLinkedInURL(requestDTO.getLinkedInUrl());
        }
        if (requestDTO.getSkills() != null) {
            developer.setSkills(skillService.resolveSkills(requestDTO.getSkills()));
        }

        ensureUniqueFields(developer.getEmail(), developer.getPhoneNumber(),
                developer.getGithubInURL(), developer.getLinkedInURL(), developerId);
        return toResponse(saveDeveloper(developer));
    }

    private Developer findDeveloper(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Developer not found with id " + developerId));
    }

    private void ensureUniqueFields(String email, String phoneNumber, String githubUrl,
                                    String linkedInUrl, Long developerId) {
        checkDuplicate(developerRepository.findByEmail(email), developerId,
                "Email is already in use");
        checkDuplicate(developerRepository.findByPhoneNumber(phoneNumber), developerId,
                "Phone number is already in use");

        if (githubUrl != null) {
            checkDuplicate(developerRepository.findByGithubInURL(githubUrl), developerId,
                    "GitHub URL is already in use");
        }
        if (linkedInUrl != null) {
            checkDuplicate(developerRepository.findByLinkedInURL(linkedInUrl), developerId,
                    "LinkedIn URL is already in use");
        }
    }

    private void checkDuplicate(Optional<Developer> existing, Long developerId, String message) {
        existing.filter(developer -> developerId == null
                        || !developer.getDeveloperId().equals(developerId))
                .ifPresent(developer -> {
                    throw new DuplicateResourceException(message);
                });
    }

    private Developer saveDeveloper(Developer developer) {
        try {
            return developerRepository.saveAndFlush(developer);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateResourceException(
                    "Email, phone number, or profile URL is already in use");
        }
    }

    private DeveloperResponseDTO toResponse(Developer developer) {
        DeveloperResponseDTO response = new DeveloperResponseDTO();
        response.setDeveloperId(developer.getDeveloperId());
        response.setName(developer.getName());
        response.setEmail(developer.getEmail());
        response.setPhoneNumber(developer.getPhoneNumber());
        response.setBio(developer.getBio());
        response.setCity(developer.getCity());
        response.setYearsOfExperience(developer.getYearsOfExperience() == null
                ? null : developer.getYearsOfExperience().intValue());
        response.setGitHubUrl(developer.getGithubInURL());
        response.setLinkedInUrl(developer.getLinkedInURL());
        response.setSkills(skillService.getSkillResponses(developer.getSkills()));
        response.setCreatedAt(developer.getCreatedAt());
        response.setUpdatedAt(developer.getUpdatedAt());
        return response;
    }
}
