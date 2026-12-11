package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DevConnectApiIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void developerAndProjectModulesWorkEndToEnd() throws Exception {
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        String firstDeveloperResponse = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Riya",
                                  "email": "riya@test.com",
                                  "phoneNumber": "1111111111",
                                  "bio": "Backend developer",
                                  "skills": ["Java", "Spring"],
                                  "linkedInUrl": "https://linkedin.com/in/riya",
                                  "githubUrl": "https://github.com/riya"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.developerId").isNumber())
                .andExpect(jsonPath("$.name").value("Riya"))
                .andExpect(jsonPath("$.skills.length()").value(2))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andExpect(jsonPath("$.id").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        long firstDeveloperId = ((Number) JsonPath.read(firstDeveloperResponse, "$.developerId")).longValue();

        String secondDeveloperResponse = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Arjun",
                                  "email": "arjun@test.com",
                                  "phoneNumber": "2222222222",
                                  "bio": "Python developer",
                                  "skills": ["Python"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long secondDeveloperId = ((Number) JsonPath.read(secondDeveloperResponse, "$.developerId")).longValue();

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Duplicate",
                                  "email": "riya@test.com",
                                  "phoneNumber": "3333333333",
                                  "bio": "Duplicate email"
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Duplicate Phone",
                                  "email": "different@test.com",
                                  "phoneNumber": "1111111111",
                                  "bio": "Duplicate phone number"
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Incomplete",
                                  "email": "incomplete@test.com",
                                  "phoneNumber": "4444444444"
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "email": "oversized@test.com",
                                  "phoneNumber": "5555555555",
                                  "bio": "Oversized name"
                                }
                                """.formatted("x".repeat(256))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/developers/{id}", firstDeveloperId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("riya@test.com"));

        mockMvc.perform(get("/api/v1/developers/{id}", 999999))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/developers/{id}", 999999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Unknown",
                                  "email": "unknown@test.com",
                                  "phoneNumber": "9999999999",
                                  "bio": "Unknown developer"
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/developers/{id}", 999999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].developerId").value(firstDeveloperId));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(patch("/api/v1/developers/{id}", firstDeveloperId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Riya Updated",
                                  "bio": null,
                                  "skills": ["Spring Boot"],
                                  "githubUrl": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Riya Updated"))
                .andExpect(jsonPath("$.bio").value("Backend developer"))
                .andExpect(jsonPath("$.githubUrl").value("https://github.com/riya"))
                .andExpect(jsonPath("$.skills[0]").value("Spring Boot"));

        mockMvc.perform(put("/api/v1/developers/{id}", firstDeveloperId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Riya Replacement",
                                  "email": "riya@test.com",
                                  "phoneNumber": "1111111111",
                                  "bio": "Full stack developer",
                                  "skills": ["Java", "React"],
                                  "linkedInUrl": null,
                                  "githubUrl": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Riya Replacement"))
                .andExpect(jsonPath("$.bio").value("Full stack developer"))
                .andExpect(jsonPath("$.skills.length()").value(2))
                .andExpect(jsonPath("$.linkedInUrl").doesNotExist())
                .andExpect(jsonPath("$.githubUrl").doesNotExist());

        String firstProjectResponse = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect",
                                  "description": "Developer collaboration platform",
                                  "skills": ["Java", "Spring Boot"],
                                  "ownerId": %d,
                                  "githubUrl": "https://github.com/riya/devconnect",
                                  "memberIds": [%d]
                                }
                                """.formatted(firstDeveloperId, secondDeveloperId)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.projectId").isNumber())
                .andExpect(jsonPath("$.ownerId").value(firstDeveloperId))
                .andExpect(jsonPath("$.memberIds[0]").value(secondDeveloperId))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.owner").doesNotExist())
                .andExpect(jsonPath("$.members").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        long firstProjectId = ((Number) JsonPath.read(firstProjectResponse, "$.projectId")).longValue();

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "Data Pipeline",
                                  "description": "Analytics pipeline",
                                  "skills": ["Python"],
                                  "ownerId": %d,
                                  "memberIds": [%d]
                                }
                                """.formatted(secondDeveloperId, firstDeveloperId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "devconnect",
                                  "ownerId": %d
                                }
                                """.formatted(firstDeveloperId)))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "Unknown Owner",
                                  "ownerId": 999999
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "Unknown Member",
                                  "ownerId": %d,
                                  "memberIds": [999999]
                                }
                                """.formatted(firstDeveloperId)))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Missing title and owner"
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "%s",
                                  "ownerId": %d
                                }
                                """.formatted("x".repeat(256), firstDeveloperId)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/projects/{id}", firstProjectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect"));

        mockMvc.perform(get("/api/v1/projects/{id}", 999999))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/projects/{id}", 999999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "Unknown",
                                  "ownerId": %d
                                }
                                """.formatted(firstDeveloperId)))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/projects/{id}", 999999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].projectId").value(firstProjectId));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/v1/projects/developers/{id}", firstDeveloperId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/v1/projects/developers/{id}", 999999))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/projects/{id}", firstProjectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": null,
                                  "description": "Updated description",
                                  "skills": [],
                                  "githubUrl": null,
                                  "memberIds": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.skills.length()").value(0))
                .andExpect(jsonPath("$.githubUrl").value("https://github.com/riya/devconnect"))
                .andExpect(jsonPath("$.memberIds.length()").value(1));

        mockMvc.perform(put("/api/v1/projects/{id}", firstProjectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect Replacement",
                                  "description": "Replacement description",
                                  "skills": ["React"],
                                  "ownerId": %d,
                                  "githubUrl": null,
                                  "memberIds": []
                                }
                                """.formatted(firstDeveloperId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect Replacement"))
                .andExpect(jsonPath("$.description").value("Replacement description"))
                .andExpect(jsonPath("$.skills[0]").value("React"))
                .andExpect(jsonPath("$.githubUrl").doesNotExist())
                .andExpect(jsonPath("$.memberIds.length()").value(0));

        mockMvc.perform(get("/api/v1/projects/developers/{id}", secondDeveloperId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        entityManager.flush();
        entityManager.clear();

        assertThat(developerRepository.count()).isEqualTo(2);
        assertThat(projectRepository.count()).isEqualTo(2);
        Project persistedProject = projectRepository.findById(firstProjectId).orElseThrow();
        assertThat(persistedProject.getProjectTitle()).isEqualTo("DevConnect Replacement");
        assertThat(persistedProject.getSkills()).containsExactly("React");
        assertThat(persistedProject.getMembers()).isEmpty();
        assertThat(persistedProject.getCreatedAt()).isNotNull();
    }
}
