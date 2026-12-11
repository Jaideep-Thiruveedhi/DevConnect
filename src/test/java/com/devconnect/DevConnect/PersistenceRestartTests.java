package com.devconnect.DevConnect;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.skill.SkillRequestDTO;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.service.DeveloperService;
import com.devconnect.DevConnect.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PersistenceRestartTests {

    @TempDir
    Path tempDirectory;

    @Test
    void dataAndRelationshipsSurviveApplicationRestart() {
        String databasePath = tempDirectory.toAbsolutePath().toString().replace('\\', '/')
                + "/devconnect-restart";
        Long developerId;
        Long projectId;

        try (ConfigurableApplicationContext firstApplication = application(databasePath)) {
            DeveloperService developerService = firstApplication.getBean(DeveloperService.class);
            ProjectService projectService = firstApplication.getBean(ProjectService.class);

            CreateDeveloperRequestDTO developerRequest = new CreateDeveloperRequestDTO();
            developerRequest.setName("Persistent Developer");
            developerRequest.setEmail("persistent@test.com");
            developerRequest.setPhoneNumber("1234567890");
            developerRequest.setBio("Persistence verification");
            developerRequest.setCity("Delhi");
            developerRequest.setYearsOfExperience(3);
            developerRequest.setSkills(List.of(new SkillRequestDTO("Java", "Backend")));
            DeveloperResponseDTO developer = developerService.addDeveloper(developerRequest);
            developerId = developer.getDeveloperId();

            CreateProjectRequestDTO projectRequest = new CreateProjectRequestDTO();
            projectRequest.setTitle("Persistent Project");
            projectRequest.setDescription("Stored across an application restart");
            projectRequest.setOwnerId(developerId);
            projectRequest.setSkills(List.of(new SkillRequestDTO("Java", "Backend")));
            ProjectResponseDTO project = projectService.addProject(projectRequest);
            projectId = project.getProjectId();
        }

        try (ConfigurableApplicationContext restartedApplication = application(databasePath)) {
            DeveloperService developerService = restartedApplication.getBean(DeveloperService.class);
            ProjectService projectService = restartedApplication.getBean(ProjectService.class);

            DeveloperResponseDTO developer = developerService.getDeveloperByID(developerId);
            assertThat(developer.getEmail()).isEqualTo("persistent@test.com");
            assertThat(developer.getSkills())
                    .extracting("name")
                    .containsExactly("Java");

            ProjectResponseDTO project = projectService.getProjectByID(projectId);
            assertThat(project.getTitle()).isEqualTo("Persistent Project");
            assertThat(project.getOwnerId()).isEqualTo(developerId);
            assertThat(project.getSkills())
                    .extracting("name")
                    .containsExactly("Java");
            assertThat(project.getMembers())
                    .hasSize(1)
                    .allSatisfy(member -> {
                        assertThat(member.getDeveloperId()).isEqualTo(developerId);
                        assertThat(member.getMemberRole()).isEqualTo(MemberRole.OWNER);
                        assertThat(member.getJoinedAt()).isNotNull();
                    });
        }
    }

    private ConfigurableApplicationContext application(String databasePath) {
        return new SpringApplicationBuilder(DevConnectApplication.class)
                .web(WebApplicationType.NONE)
                .run(
                        "--spring.main.banner-mode=off",
                        "--spring.datasource.url=jdbc:h2:file:" + databasePath + ";MODE=PostgreSQL",
                        "--spring.datasource.username=sa",
                        "--spring.datasource.password=",
                        "--spring.datasource.driver-class-name=org.h2.Driver",
                        "--spring.datasource.hikari.minimum-idle=0",
                        "--spring.jpa.hibernate.ddl-auto=update",
                        "--spring.jpa.show-sql=false",
                        "--spring.jpa.open-in-view=false");
    }
}
