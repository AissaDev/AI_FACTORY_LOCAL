package io.aifactorylocal.api.job;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.aifactorylocal.api.project.ProjectEntity;
import io.aifactorylocal.api.project.ProjectRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class JobControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ProjectRepository projectRepository;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void createsAndListsAQueuedJobForAProject() throws Exception {
        ProjectEntity project = projectRepository.save(new ProjectEntity("RAG project", null));
        String response = mockMvc.perform(post("/api/v1/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", project.getId(), "type", "RAG_INGESTION",
                                "name", "Index support documents"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("QUEUED")))
                .andReturn().getResponse().getContentAsString();
        String jobId = objectMapper.readTree(response).get("id").asText();
        mockMvc.perform(get("/api/v1/jobs").param("projectId", project.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id", is(jobId)));
    }

    @Test
    void rejectsCreationForAnUnknownProject() throws Exception {
        mockMvc.perform(post("/api/v1/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", UUID.randomUUID(), "type", "TRAINING", "name", "Unknown project job"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title", is("Project not found")));
    }

    @Test
    void cancelsAQueuedJob() throws Exception {
        ProjectEntity project = projectRepository.save(new ProjectEntity("Training project", null));
        String response = mockMvc.perform(post("/api/v1/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "projectId", project.getId(), "type", "TRAINING", "name", "Fine tune model"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String jobId = objectMapper.readTree(response).get("id").asText();
        mockMvc.perform(post("/api/v1/jobs/{id}/cancel", jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("CANCELLED")))
                .andExpect(jsonPath("$.finishedAt").exists());

        mockMvc.perform(post("/api/v1/jobs/{id}/cancel", jobId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title", is("Invalid job state")));
    }
}
