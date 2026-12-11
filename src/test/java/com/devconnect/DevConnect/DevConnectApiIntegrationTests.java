package com.devconnect.DevConnect;

import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DevConnectApiIntegrationTests {

    private static final String DEVELOPERS = "/api/v1/developers";
    private static final String PROJECTS = "/api/v1/projects";
    private static final long UNKNOWN_ID = 999_999L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Test
    void allDeveloperAndProjectEndpointsWorkTogetherAndPersistTheirContracts() throws Exception {
        assertEmptyList(get(DEVELOPERS));
        assertEmptyList(get(PROJECTS));
        assertEmptyList(get(DEVELOPERS + "/search").param("skill", "Java"));
        assertEmptyList(get(PROJECTS + "/search").param("skill", "Java"));

        String aliceRequest = developerJson(
                "Alice Example", "alice@example.test", "+1-555-0100", "Original bio",
                "Original City", 5, "https://github.test/alice", "https://linkedin.test/alice",
                skills("Java", "Backend", "Spring", "Backend"));
        MvcResult aliceCreateResult = mockMvc.perform(post(DEVELOPERS)
                        .contentType(MediaType.APPLICATION_JSON).content(aliceRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.developerId").isNumber())
                .andExpect(jsonPath("$.name").value("Alice Example"))
                .andExpect(jsonPath("$.email").value("alice@example.test"))
                .andExpect(jsonPath("$.phoneNumber").value("+1-555-0100"))
                .andExpect(jsonPath("$.bio").value("Original bio"))
                .andExpect(jsonPath("$.city").value("Original City"))
                .andExpect(jsonPath("$.yearsOfExperience").value(5))
                .andExpect(jsonPath("$.gitHubUrl").value("https://github.test/alice"))
                .andExpect(jsonPath("$.linkedInUrl").value("https://linkedin.test/alice"))
                .andExpect(jsonPath("$.skills.length()").value(2))
                .andExpect(jsonPath("$.skills[0].skillId").isNumber())
                .andExpect(jsonPath("$.skills[0].name").value("Java"))
                .andExpect(jsonPath("$.skills[0].category").value("Backend"))
                .andExpect(jsonPath("$.skills[1].name").value("Spring"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andReturn();
        String aliceCreated = body(aliceCreateResult);
        assertDeveloperDto(aliceCreated);
        long aliceId = id(aliceCreated, "developerId");
        long javaSkillId = idFromObject(aliceCreated, "$.skills[0]", "skillId");
        assertThat(aliceCreateResult.getResponse().getHeader(HttpHeaders.LOCATION))
                .isEqualTo(DEVELOPERS + "/" + aliceId);

        MvcResult bobCreateResult = mockMvc.perform(post(DEVELOPERS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(developerJson(
                                "Bob Example", "bob@example.test", "+1-555-0200", "Bob bio",
                                "Bob City", 7, "https://github.test/bob", "https://linkedin.test/bob",
                                skills("Python", "Backend"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.developerId").isNumber())
                .andExpect(jsonPath("$.name").value("Bob Example"))
                .andExpect(jsonPath("$.skills.length()").value(1))
                .andExpect(jsonPath("$.skills[0].name").value("Python"))
                .andReturn();
        String bobCreated = body(bobCreateResult);
        assertDeveloperDto(bobCreated);
        long bobId = id(bobCreated, "developerId");
        long pythonSkillId = idFromObject(bobCreated, "$.skills[0]", "skillId");
        assertThat(bobCreateResult.getResponse().getHeader(HttpHeaders.LOCATION))
                .isEqualTo(DEVELOPERS + "/" + bobId);
        assertThat(bobId).isNotEqualTo(aliceId);

        List<String> duplicateDeveloperRequests = List.of(
                developerJson("Duplicate Email", "alice@example.test", "+1-555-0301", "Bio",
                        null, 1, "https://github.test/email-copy", "https://linkedin.test/email-copy", "[]"),
                developerJson("Duplicate Phone", "phone-copy@example.test", "+1-555-0100", "Bio",
                        null, 1, "https://github.test/phone-copy", "https://linkedin.test/phone-copy", "[]"),
                developerJson("Duplicate GitHub", "github-copy@example.test", "+1-555-0303", "Bio",
                        null, 1, "https://github.test/alice", "https://linkedin.test/github-copy", "[]"),
                developerJson("Duplicate LinkedIn", "linkedin-copy@example.test", "+1-555-0304", "Bio",
                        null, 1, "https://github.test/linkedin-copy", "https://linkedin.test/alice", "[]"));
        for (String duplicateRequest : duplicateDeveloperRequests) {
            mockMvc.perform(post(DEVELOPERS)
                            .contentType(MediaType.APPLICATION_JSON).content(duplicateRequest))
                    .andExpect(status().isConflict());
        }
        mockMvc.perform(post(DEVELOPERS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(developerJson(null, null, null, null, null,
                                null, null, null, "[]")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(DEVELOPERS + "/{id}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.developerId").value(aliceId))
                .andExpect(jsonPath("$.name").value("Alice Example"));
        MvcResult developerListResult = mockMvc.perform(get(DEVELOPERS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();
        assertThat(idsFromArray(body(developerListResult), "developerId"))
                .containsExactlyInAnyOrder(aliceId, bobId);
        MvcResult developerSearchResult = mockMvc.perform(get(DEVELOPERS + "/search")
                        .param("skill", "jAvA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn();
        assertThat(idsFromArray(body(developerSearchResult), "developerId"))
                .containsExactly(aliceId);
        assertEmptyList(get(DEVELOPERS + "/search").param("skill", "Rust"));
        assertEmptyList(get(PROJECTS + "/developers/{id}", bobId));

        String alicePatched = body(mockMvc.perform(patch(DEVELOPERS + "/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Patched",
                                  "email": null,
                                  "phoneNumber": null,
                                  "bio": null,
                                  "city": null,
                                  "yearsOfExperience": null,
                                  "gitHubUrl": null,
                                  "linkedInUrl": null,
                                  "skills": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Patched"))
                .andExpect(jsonPath("$.email").value("alice@example.test"))
                .andExpect(jsonPath("$.phoneNumber").value("+1-555-0100"))
                .andExpect(jsonPath("$.bio").value("Original bio"))
                .andExpect(jsonPath("$.city").value("Original City"))
                .andExpect(jsonPath("$.yearsOfExperience").value(5))
                .andExpect(jsonPath("$.gitHubUrl").value("https://github.test/alice"))
                .andExpect(jsonPath("$.linkedInUrl").value("https://linkedin.test/alice"))
                .andExpect(jsonPath("$.skills.length()").value(2))
                .andReturn());
        assertDeveloperDto(alicePatched);

        String aliceReplaced = body(mockMvc.perform(put(DEVELOPERS + "/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(developerJson(
                                "Alice Replaced", "alice.replaced@example.test", "+1-555-0110",
                                "Replacement bio", null, 9, null, null, "[]")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.developerId").value(aliceId))
                .andExpect(jsonPath("$.name").value("Alice Replaced"))
                .andExpect(jsonPath("$.email").value("alice.replaced@example.test"))
                .andExpect(jsonPath("$.phoneNumber").value("+1-555-0110"))
                .andExpect(jsonPath("$.bio").value("Replacement bio"))
                .andExpect(jsonPath("$.city").doesNotExist())
                .andExpect(jsonPath("$.yearsOfExperience").value(9))
                .andExpect(jsonPath("$.gitHubUrl").doesNotExist())
                .andExpect(jsonPath("$.linkedInUrl").doesNotExist())
                .andExpect(jsonPath("$.skills").isArray())
                .andExpect(jsonPath("$.skills.length()").value(0))
                .andReturn());
        assertDeveloperDto(aliceReplaced);

        mockMvc.perform(get(DEVELOPERS + "/{id}", UNKNOWN_ID))
                .andExpect(status().isNotFound());
        mockMvc.perform(put(DEVELOPERS + "/{id}", UNKNOWN_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(developerJson(
                                "Missing Developer", "missing@example.test", "+1-555-0999", "Bio",
                                null, 2, null, null, "[]")))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch(DEVELOPERS + "/{id}", UNKNOWN_ID)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());

        String alphaRequest = projectJson(
                "Project Alpha", "Alpha description", "IN_PROGRESS", aliceId,
                skills("Java", "Backend", "Spring", "Backend"),
                members(bobId, "ADMIN"));
        MvcResult alphaCreateResult = mockMvc.perform(post(PROJECTS)
                        .contentType(MediaType.APPLICATION_JSON).content(alphaRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").isNumber())
                .andExpect(jsonPath("$.title").value("Project Alpha"))
                .andExpect(jsonPath("$.description").value("Alpha description"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.ownerId").value(aliceId))
                .andExpect(jsonPath("$.skills.length()").value(2))
                .andExpect(jsonPath("$.skills[0].name").value("Java"))
                .andExpect(jsonPath("$.members.length()").value(2))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andReturn();
        String alphaCreated = body(alphaCreateResult);
        assertProjectDto(alphaCreated);
        long alphaId = id(alphaCreated, "projectId");
        assertThat(alphaCreateResult.getResponse().getHeader(HttpHeaders.LOCATION))
                .isEqualTo(PROJECTS + "/" + alphaId);
        assertThat(idFromObject(alphaCreated, "$.skills[0]", "skillId")).isEqualTo(javaSkillId);
        assertMember(alphaCreated, aliceId, "OWNER");
        assertMember(alphaCreated, bobId, "ADMIN");
        String alphaOwnerJoinedAt = joinedAt(alphaCreated, aliceId);
        String alphaBobJoinedAt = joinedAt(alphaCreated, bobId);
        assertThat(alphaOwnerJoinedAt).isNotBlank();
        assertThat(alphaBobJoinedAt).isNotBlank();

        MvcResult betaCreateResult = mockMvc.perform(post(PROJECTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(
                                "Project Beta", "Beta description", null, bobId,
                                skills("Java", "Backend", "Python", "Backend"),
                                members(aliceId, "MENTOR"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").isNumber())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.ownerId").value(bobId))
                .andExpect(jsonPath("$.members.length()").value(2))
                .andReturn();
        String betaCreated = body(betaCreateResult);
        assertProjectDto(betaCreated);
        long betaId = id(betaCreated, "projectId");
        assertThat(betaCreateResult.getResponse().getHeader(HttpHeaders.LOCATION))
                .isEqualTo(PROJECTS + "/" + betaId);
        assertThat(idFromObject(betaCreated, "$.skills[0]", "skillId")).isEqualTo(javaSkillId);
        assertThat(idFromObject(betaCreated, "$.skills[1]", "skillId")).isEqualTo(pythonSkillId);
        assertMember(betaCreated, bobId, "OWNER");
        assertMember(betaCreated, aliceId, "MENTOR");
        String betaOwnerJoinedAt = joinedAt(betaCreated, bobId);

        mockMvc.perform(post(PROJECTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson("project alpha", "Duplicate title", "OPEN", aliceId,
                                "[]", "[]")))
                .andExpect(status().isConflict());
        mockMvc.perform(post(PROJECTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson("Unknown Owner", "Description", "OPEN", UNKNOWN_ID,
                                "[]", "[]")))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(PROJECTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson("Unknown Member", "Description", "OPEN", aliceId,
                                "[]", members(UNKNOWN_ID, "CONTRIBUTOR"))))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(PROJECTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson("Invalid Owner Role", "Description", "OPEN", aliceId,
                                "[]", members(bobId, "OWNER"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(PROJECTS)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(PROJECTS + "/{id}", alphaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(alphaId))
                .andExpect(jsonPath("$.title").value("Project Alpha"));
        MvcResult projectListResult = mockMvc.perform(get(PROJECTS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();
        assertThat(idsFromArray(body(projectListResult), "projectId"))
                .containsExactlyInAnyOrder(alphaId, betaId);
        MvcResult projectSearchResult = mockMvc.perform(get(PROJECTS + "/search")
                        .param("skill", "jAvA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();
        assertThat(idsFromArray(body(projectSearchResult), "projectId"))
                .containsExactlyInAnyOrder(alphaId, betaId);
        assertEmptyList(get(PROJECTS + "/search").param("skill", "Rust"));

        MvcResult aliceProjectsBeforeUpdates = mockMvc.perform(
                        get(PROJECTS + "/developers/{developerId}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();
        assertThat(idsFromArray(body(aliceProjectsBeforeUpdates), "projectId"))
                .containsExactlyInAnyOrder(alphaId, betaId);
        MvcResult bobProjectsBeforeUpdates = mockMvc.perform(
                        get(PROJECTS + "/developers/{developerId}", bobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();
        assertThat(idsFromArray(body(bobProjectsBeforeUpdates), "projectId"))
                .containsExactlyInAnyOrder(alphaId, betaId);
        mockMvc.perform(get(PROJECTS + "/developers/{developerId}", UNKNOWN_ID))
                .andExpect(status().isNotFound());

        String alphaPatchedWithNullMembers = body(mockMvc.perform(patch(PROJECTS + "/{id}", alphaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": null,
                                  "description": null,
                                  "status": null,
                                  "ownerId": null,
                                  "skills": [],
                                  "members": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Project Alpha"))
                .andExpect(jsonPath("$.description").value("Alpha description"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.ownerId").value(aliceId))
                .andExpect(jsonPath("$.skills.length()").value(0))
                .andExpect(jsonPath("$.members.length()").value(2))
                .andReturn());
        assertProjectDto(alphaPatchedWithNullMembers);
        assertThat(joinedAt(alphaPatchedWithNullMembers, aliceId)).isEqualTo(alphaOwnerJoinedAt);
        assertThat(joinedAt(alphaPatchedWithNullMembers, bobId)).isEqualTo(alphaBobJoinedAt);

        String alphaPatchedWithOmittedMembers = body(mockMvc.perform(patch(PROJECTS + "/{id}", alphaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": null,
                                  "description": null,
                                  "status": null,
                                  "skills": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Project Alpha"))
                .andExpect(jsonPath("$.description").value("Alpha description"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.skills.length()").value(0))
                .andExpect(jsonPath("$.members.length()").value(2))
                .andReturn());
        assertProjectDto(alphaPatchedWithOmittedMembers);
        assertThat(joinedAt(alphaPatchedWithOmittedMembers, aliceId)).isEqualTo(alphaOwnerJoinedAt);
        assertThat(joinedAt(alphaPatchedWithOmittedMembers, bobId)).isEqualTo(alphaBobJoinedAt);

        String alphaReplaced = body(mockMvc.perform(put(PROJECTS + "/{id}", alphaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(
                                "Project Alpha Replaced", "Alpha replacement", "COMPLETED", aliceId,
                                skills("Java", "Backend"), members(bobId, "CONTRIBUTOR"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(alphaId))
                .andExpect(jsonPath("$.title").value("Project Alpha Replaced"))
                .andExpect(jsonPath("$.description").value("Alpha replacement"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.ownerId").value(aliceId))
                .andExpect(jsonPath("$.skills.length()").value(1))
                .andExpect(jsonPath("$.skills[0].name").value("Java"))
                .andExpect(jsonPath("$.members.length()").value(2))
                .andReturn());
        assertProjectDto(alphaReplaced);
        assertMember(alphaReplaced, aliceId, "OWNER");
        assertMember(alphaReplaced, bobId, "CONTRIBUTOR");
        assertThat(joinedAt(alphaReplaced, aliceId)).isEqualTo(alphaOwnerJoinedAt);
        assertThat(joinedAt(alphaReplaced, bobId)).isEqualTo(alphaBobJoinedAt);

        String betaReplaced = body(mockMvc.perform(put(PROJECTS + "/{id}", betaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson(
                                "Project Beta Replaced", "Beta replacement", null, bobId,
                                "[]", "[]")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectId").value(betaId))
                .andExpect(jsonPath("$.title").value("Project Beta Replaced"))
                .andExpect(jsonPath("$.description").value("Beta replacement"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.ownerId").value(bobId))
                .andExpect(jsonPath("$.skills.length()").value(0))
                .andExpect(jsonPath("$.members.length()").value(1))
                .andReturn());
        assertProjectDto(betaReplaced);
        assertMember(betaReplaced, bobId, "OWNER");
        assertThat(joinedAt(betaReplaced, bobId)).isEqualTo(betaOwnerJoinedAt);

        MvcResult aliceProjectsAfterUpdates = mockMvc.perform(
                        get(PROJECTS + "/developers/{developerId}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andReturn();
        assertThat(idsFromArray(body(aliceProjectsAfterUpdates), "projectId"))
                .containsExactly(alphaId);
        MvcResult bobProjectsAfterUpdates = mockMvc.perform(
                        get(PROJECTS + "/developers/{developerId}", bobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();
        assertThat(idsFromArray(body(bobProjectsAfterUpdates), "projectId"))
                .containsExactlyInAnyOrder(alphaId, betaId);

        mockMvc.perform(get(PROJECTS + "/{id}", UNKNOWN_ID))
                .andExpect(status().isNotFound());
        mockMvc.perform(put(PROJECTS + "/{id}", UNKNOWN_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(projectJson("Missing Project", "Description", "OPEN", aliceId,
                                "[]", "[]")))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch(PROJECTS + "/{id}", UNKNOWN_ID)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());

        entityManager.flush();
        entityManager.clear();

        assertThat(developerRepository.count()).isEqualTo(2);
        assertThat(projectRepository.count()).isEqualTo(2);

        Developer persistedAlice = developerRepository.findById(aliceId).orElseThrow();
        Developer persistedBob = developerRepository.findById(bobId).orElseThrow();
        assertThat(persistedAlice.getName()).isEqualTo("Alice Replaced");
        assertThat(persistedAlice.getEmail()).isEqualTo("alice.replaced@example.test");
        assertThat(persistedAlice.getPhoneNumber()).isEqualTo("+1-555-0110");
        assertThat(persistedAlice.getBio()).isEqualTo("Replacement bio");
        assertThat(persistedAlice.getCity()).isNull();
        assertThat(persistedAlice.getYearsOfExperience()).isEqualTo(9.0);
        assertThat(persistedAlice.getGithubInURL()).isNull();
        assertThat(persistedAlice.getLinkedInURL()).isNull();
        assertThat(persistedAlice.getSkills()).isEmpty();
        assertThat(persistedBob.getEmail()).isEqualTo("bob@example.test");
        assertThat(persistedBob.getSkills()).extracting(Skill::getName).containsExactly("Python");

        Project persistedAlpha = projectRepository.findById(alphaId).orElseThrow();
        Project persistedBeta = projectRepository.findById(betaId).orElseThrow();
        assertThat(persistedAlpha.getTitle()).isEqualTo("Project Alpha Replaced");
        assertThat(persistedAlpha.getDescription()).isEqualTo("Alpha replacement");
        assertThat(persistedAlpha.getStatus()).isEqualTo(ProjectStatus.COMPLETED);
        assertThat(persistedAlpha.getOwner().getDeveloperId()).isEqualTo(aliceId);
        assertThat(persistedAlpha.getSkills()).extracting(Skill::getName).containsExactly("Java");
        assertThat(persistedAlpha.getMembers()).hasSize(2);
        assertThat(persistedMember(persistedAlpha, aliceId).getMemberRole()).isEqualTo(MemberRole.OWNER);
        assertThat(persistedMember(persistedAlpha, bobId).getMemberRole()).isEqualTo(MemberRole.CONTRIBUTOR);
        assertThat(persistedMember(persistedAlpha, aliceId).getJoinedAt()).isNotNull();
        assertThat(persistedMember(persistedAlpha, bobId).getJoinedAt()).isNotNull();

        assertThat(persistedBeta.getTitle()).isEqualTo("Project Beta Replaced");
        assertThat(persistedBeta.getDescription()).isEqualTo("Beta replacement");
        assertThat(persistedBeta.getStatus()).isEqualTo(ProjectStatus.OPEN);
        assertThat(persistedBeta.getOwner().getDeveloperId()).isEqualTo(bobId);
        assertThat(persistedBeta.getSkills()).isEmpty();
        assertThat(persistedBeta.getMembers()).hasSize(1);
        assertThat(persistedMember(persistedBeta, bobId).getMemberRole()).isEqualTo(MemberRole.OWNER);

        assertThat(projectRepository.findProjectsByDeveloperId(aliceId))
                .extracting(Project::getProjectId).containsExactly(alphaId);
        assertThat(projectRepository.findProjectsByDeveloperId(bobId))
                .extracting(Project::getProjectId).containsExactlyInAnyOrder(alphaId, betaId);

        String reloadedAlpha = body(mockMvc.perform(get(PROJECTS + "/{id}", alphaId))
                .andExpect(status().isOk())
                .andReturn());
        assertProjectDto(reloadedAlpha);
        String reloadedAlice = body(mockMvc.perform(get(DEVELOPERS + "/{id}", aliceId))
                .andExpect(status().isOk())
                .andReturn());
        assertDeveloperDto(reloadedAlice);
    }

    private void assertEmptyList(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request)
            throws Exception {
        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private void assertDeveloperDto(String json) {
        Map<String, Object> response = JsonPath.read(json, "$");
        assertThat(response.keySet()).containsExactlyInAnyOrder(
                "developerId", "name", "email", "phoneNumber", "bio", "city",
                "yearsOfExperience", "gitHubUrl", "linkedInUrl", "skills", "createdAt", "updatedAt");
        assertThat(response.get("developerId")).isInstanceOf(Number.class);
        List<Map<String, Object>> skillResponses = JsonPath.read(json, "$.skills");
        for (Map<String, Object> skill : skillResponses) {
            assertThat(skill.keySet()).containsExactlyInAnyOrder("skillId", "name", "category");
        }
    }

    private void assertProjectDto(String json) {
        Map<String, Object> response = JsonPath.read(json, "$");
        assertThat(response.keySet()).containsExactlyInAnyOrder(
                "projectId", "title", "description", "status", "ownerId", "skills",
                "members", "createdAt", "updatedAt");
        assertThat(response.get("projectId")).isInstanceOf(Number.class);
        assertThat(response.get("ownerId")).isInstanceOf(Number.class);
        List<Map<String, Object>> skillResponses = JsonPath.read(json, "$.skills");
        for (Map<String, Object> skill : skillResponses) {
            assertThat(skill.keySet()).containsExactlyInAnyOrder("skillId", "name", "category");
        }
        List<Map<String, Object>> memberResponses = JsonPath.read(json, "$.members");
        for (Map<String, Object> member : memberResponses) {
            assertThat(member.keySet()).containsExactlyInAnyOrder("developerId", "memberRole", "joinedAt");
            assertThat(member.get("developerId")).isInstanceOf(Number.class);
            assertThat(member.get("joinedAt")).isNotNull();
        }
    }

    private void assertMember(String json, long developerId, String role) {
        assertThat(member(json, developerId).get("memberRole")).isEqualTo(role);
    }

    private String joinedAt(String json, long developerId) {
        return (String) member(json, developerId).get("joinedAt");
    }

    private Map<String, Object> member(String json, long developerId) {
        List<Map<String, Object>> members = JsonPath.read(json, "$.members");
        return members.stream()
                .filter(member -> ((Number) member.get("developerId")).longValue() == developerId)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing member " + developerId));
    }

    private ProjectMember persistedMember(Project project, long developerId) {
        return project.getMembers().stream()
                .filter(member -> member.getDeveloper().getDeveloperId() == developerId)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing persisted member " + developerId));
    }

    private long id(String json, String property) {
        return idFromObject(json, "$", property);
    }

    private long idFromObject(String json, String path, String property) {
        Map<String, Object> object = JsonPath.read(json, path);
        return ((Number) object.get(property)).longValue();
    }

    private List<Long> idsFromArray(String json, String property) {
        List<Map<String, Object>> objects = JsonPath.read(json, "$");
        return objects.stream()
                .map(object -> ((Number) object.get(property)).longValue())
                .toList();
    }

    private String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString();
    }

    private String developerJson(String name, String email, String phoneNumber, String bio,
                                 String city, Integer yearsOfExperience, String gitHubUrl,
                                 String linkedInUrl, String skillsJson) {
        return """
                {
                  "name": %s,
                  "email": %s,
                  "phoneNumber": %s,
                  "bio": %s,
                  "city": %s,
                  "yearsOfExperience": %s,
                  "gitHubUrl": %s,
                  "linkedInUrl": %s,
                  "skills": %s
                }
                """.formatted(jsonString(name), jsonString(email), jsonString(phoneNumber),
                jsonString(bio), jsonString(city),
                yearsOfExperience == null ? "null" : yearsOfExperience.toString(),
                jsonString(gitHubUrl), jsonString(linkedInUrl), skillsJson);
    }

    private String projectJson(String title, String description, String status, Long ownerId,
                               String skillsJson, String membersJson) {
        return """
                {
                  "title": %s,
                  "description": %s,
                  "status": %s,
                  "ownerId": %s,
                  "skills": %s,
                  "members": %s
                }
                """.formatted(jsonString(title), jsonString(description), jsonString(status),
                ownerId == null ? "null" : ownerId.toString(), skillsJson, membersJson);
    }

    private String skills(String firstName, String firstCategory, String secondName, String secondCategory) {
        return """
                [
                  {"name": %s, "category": %s},
                  {"name": %s, "category": %s}
                ]
                """.formatted(jsonString(firstName), jsonString(firstCategory),
                jsonString(secondName), jsonString(secondCategory));
    }

    private String skills(String name, String category) {
        return "[{\"name\": %s, \"category\": %s}]".formatted(jsonString(name), jsonString(category));
    }

    private String members(long developerId, String role) {
        return "[{\"developerId\": %d, \"memberRole\": %s}]"
                .formatted(developerId, jsonString(role));
    }

    private String jsonString(String value) {
        if (value == null) {
            return "null";
        }
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
