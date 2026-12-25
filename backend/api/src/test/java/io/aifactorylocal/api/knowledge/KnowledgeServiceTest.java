package io.aifactorylocal.api.knowledge;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class KnowledgeServiceTest {

    @Test
    void uploadsMarkdownAndMapsIndexedDocumentMetadata() {
        UUID knowledgeBaseId = UUID.randomUUID();
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://engine.test/api/v1/knowledge-bases/" + knowledgeBaseId + "/documents"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Filename", "architecture.md"))
                .andExpect(header("X-Embedding-Model", "nomic-embed-text"))
                .andExpect(header("Content-Type", "text/plain"))
                .andRespond(withSuccess("""
                        {
                          "knowledge_base_id": "%s",
                          "document_id": "document-123",
                          "file_name": "architecture.md",
                          "chunk_count": 4,
                          "embedding_model": "nomic-embed-text",
                          "vector_size": 768
                        }
                        """.formatted(knowledgeBaseId), MediaType.APPLICATION_JSON));

        KnowledgeService service = new KnowledgeService(builder.baseUrl("http://engine.test").build());
        MockMultipartFile file = new MockMultipartFile(
                "file", "..\\\\private\\\\architecture.md", "text/markdown", "Local RAG architecture".getBytes()
        );

        KnowledgeDocumentResponse response = service.ingest(knowledgeBaseId, file, "nomic-embed-text");

        assertThat(response.knowledgeBaseId()).isEqualTo(knowledgeBaseId);
        assertThat(response.fileName()).isEqualTo("architecture.md");
        assertThat(response.chunkCount()).isEqualTo(4);
        assertThat(response.vectorSize()).isEqualTo(768);
        server.verify();
    }

    @Test
    void rejectsUnsupportedFilesBeforeCallingTheEngine() {
        KnowledgeService service = new KnowledgeService(
                RestClient.builder().baseUrl("http://engine.test").build()
        );
        MockMultipartFile file = new MockMultipartFile("file", "paper.pdf", "application/pdf", "not text".getBytes());

        assertThatThrownBy(() -> service.ingest(UUID.randomUUID(), file, "nomic-embed-text"))
                .isInstanceOf(KnowledgeRequestRejectedException.class)
                .hasMessageContaining("Only .txt and .md");
    }

    @Test
    void forwardsSearchRequestsAndMapsRetrievedPassages() {
        UUID knowledgeBaseId = UUID.randomUUID();
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://engine.test/api/v1/knowledge-bases/" + knowledgeBaseId + "/search"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"query":"Where is data processed?","embedding_model":"nomic-embed-text","top_k":3}
                        """))
                .andRespond(withSuccess("""
                        {
                          "knowledge_base_id": "%s",
                          "query": "Where is data processed?",
                          "embedding_model": "nomic-embed-text",
                          "results": [{
                            "document_id": "doc-1",
                            "file_name": "architecture.md",
                            "chunk_index": 2,
                            "score": 0.92,
                            "text": "Inference runs on the local host."
                          }]
                        }
                        """.formatted(knowledgeBaseId), MediaType.APPLICATION_JSON));

        KnowledgeService service = new KnowledgeService(builder.baseUrl("http://engine.test").build());
        KnowledgeSearchResponse response = service.search(
                knowledgeBaseId,
                new KnowledgeSearchRequest("Where is data processed?", "nomic-embed-text", 3)
        );

        assertThat(response.results()).hasSize(1);
        assertThat(response.results().getFirst().score()).isEqualTo(0.92);
        assertThat(response.results().getFirst().text()).contains("local host");
        server.verify();
    }

    @Test
    void forwardsChatRequestsAndMapsCitations() {
        UUID knowledgeBaseId = UUID.randomUUID();
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://engine.test/api/v1/knowledge-bases/" + knowledgeBaseId + "/chat"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {
                          "knowledge_base_id": "%s",
                          "query": "How are prompts processed?",
                          "answer": "They are routed to Ollama [1].",
                          "embedding_model": "nomic-embed-text",
                          "generation_model": "qwen2.5:7b",
                          "citations": [{
                            "document_id": "doc-1",
                            "file_name": "architecture.md",
                            "chunk_index": 2,
                            "score": 0.92,
                            "excerpt": "Prompts are sent to the local Ollama runtime."
                          }]
                        }
                        """.formatted(knowledgeBaseId), MediaType.APPLICATION_JSON));

        KnowledgeService service = new KnowledgeService(builder.baseUrl("http://engine.test").build());
        KnowledgeChatResponse response = service.chat(
                knowledgeBaseId,
                new KnowledgeChatRequest(
                        "How are prompts processed?", "nomic-embed-text", "qwen2.5:7b", 5, 0.2
                )
        );

        assertThat(response.answer()).contains("Ollama");
        assertThat(response.citations()).hasSize(1);
        assertThat(response.citations().getFirst().fileName()).isEqualTo("architecture.md");
        server.verify();
    }

    @Test
    void mapsMissingEmbeddingModelToUnprocessableEntity() {
        UUID knowledgeBaseId = UUID.randomUUID();
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://engine.test/api/v1/knowledge-bases/" + knowledgeBaseId + "/search"))
                .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY));

        KnowledgeService service = new KnowledgeService(builder.baseUrl("http://engine.test").build());

        assertThatThrownBy(() -> service.search(
                knowledgeBaseId,
                new KnowledgeSearchRequest("query", "missing-model", 3)
        )).isInstanceOf(KnowledgeRequestRejectedException.class);
        server.verify();
    }
}
