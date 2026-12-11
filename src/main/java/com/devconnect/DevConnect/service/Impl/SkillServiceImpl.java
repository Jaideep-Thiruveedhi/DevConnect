package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.skill.SkillRequestDTO;
import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepository;

    public SkillServiceImpl(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    public List<Skill> resolveSkills(List<SkillRequestDTO> skillRequests) {
        Map<String, Skill> resolvedSkills = new LinkedHashMap<>();
        if (skillRequests == null) {
            return new ArrayList<>();
        }

        for (SkillRequestDTO request : skillRequests) {
            if (request == null) {
                throw new BadRequestException("Skill entries cannot be null");
            }

            String name = request.getName().trim();
            String category = request.getCategory().trim();
            String normalizedName = name.toLowerCase(Locale.ROOT);

            if (resolvedSkills.containsKey(normalizedName)) {
                continue;
            }

            Skill skill = skillRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> skillRepository.save(new Skill(name, category)));
            resolvedSkills.put(normalizedName, skill);
        }

        return new ArrayList<>(resolvedSkills.values());
    }

    @Override
    public List<SkillResponseDTO> getSkillResponses(List<Skill> skills) {
        return skills.stream()
                .map(skill -> new SkillResponseDTO(
                        skill.getSkillId(), skill.getName(), skill.getCategory()))
                .toList();
    }
}
