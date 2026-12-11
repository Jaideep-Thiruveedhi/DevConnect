package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.skill.SkillRequestDTO;
import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.model.Skill;

import java.util.List;

public interface SkillService {

    List<Skill> resolveSkills(List<SkillRequestDTO> skillRequests);

    List<SkillResponseDTO> getSkillResponses(List<Skill> skills);
}
