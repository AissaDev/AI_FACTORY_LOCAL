package io.aifactorylocal.api.knowledge;

import io.aifactorylocal.api.common.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(KnowledgeController.class)
@Import(ApiExceptionHandler.class)
class KnowledgeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private KnowledgeService knowledgeService;

    @Test
    void uploadsDocumentToTheSelectedProjectKnowledgeBase() throws Exception {
        UUID projectId = UUID.randomUUID();
        given(knowledgeService.ingest(eq(projectId), any(), eq("nomic-embed-text")))
                .willReturn(new KnowledgeDocumentResponse(
                        projectId, "doc-1", "architecture.md", 3, "nomic-embed-text", 768
                ));

        MockMultipartFile file = new MockMultipartFile(
                "file", "architecture.md", "text/markdown", "Local knowledge".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/knowledge-bases/{id}/documents", projectId)
                        .file(file)
                        .param("embeddingModel", "nomic-embed-text"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.knowledgeBaseId").value(projectId.toString()))
                .andExpect(jsonPath("$.chunkCount").value(3))
                .andExpect(jsonPath("$.vectorSize").value(768));
    }

    @Test
    void searchesAProjectKnowledgeBase() throws Exception {
        UUID projectId = UUID.randomUUID();
        given(knowledgeService.search(eq(projectId), any(KnowledgeSearchRequest.class)))
                .willReturn(new KnowledgeSearchResponse(
                        projectId,
                        "Where is data processed?",
                        "nomic-embed-text",
                        List.of(new KnowledgeSearchResponse.SearchResult(
                                "doc-1", "architecture.md", 1, 0.9, "Local inference"
                        ))
                ));

        mockMvc.perform(post("/api/v1/knowledge-bases/{id}/search", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"Where is data processed?","embeddingModel":"nomic-embed-text","topK":3}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].fileName").value("architecture.md"))
                .andExpect(jsonPath("$.results[0].score").value(0.9));
    }

    @Test
    void rejectsInvalidSearchLimits() throws Exception {
        mockMvc.perform(post("/api/v1/knowledge-bases/{id}/search", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"query":"Question?","embeddingModel":"nomic-embed-text","topK":99}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Request validation failed"));
    }

    @Test
    void answersKnowledgeChatWithCitations() throws Exception {
        UUID projectId = UUID.randomUUID();
        given(knowledgeService.chat(eq(projectId), any(KnowledgeChatRequest.class)))
                .willReturn(new KnowledgeChatResponse(
                        projectId,
                        "How does local RAG work?",
                        "It retrieves passages before asking the local model [1].",
                        "nomic-embed-text",
                        "qwen2.5:7b",
                        List.of(new KnowledgeChatResponse.Citation(
                                "doc-1", "rag.md", 2, 0.91, "Retrieved chunk."
                        ))
                ));

        mockMvc.perform(post("/api/v1/knowledge-bases/{id}/chat", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "query":"How does local RAG work?",
                                  "embeddingModel":"nomic-embed-text",
                                  "generationModel":"qwen2.5:7b",
                                  "topK":5,
                                  "temperature":0.2
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value(org.hamcrest.Matchers.containsString("[1]")))
                .andExpect(jsonPath("$.citations[0].fileName").value("rag.md"));
    }
}
