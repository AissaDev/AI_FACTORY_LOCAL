package io.aifactorylocal.api.knowledge;

import io.aifactorylocal.api.data.AiEngineUnavailableException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class KnowledgeService {

    private static final long MAX_DOCUMENT_SIZE_BYTES = 5L * 1024L * 1024L;

    private final RestClient aiEngineRestClient;

    public KnowledgeService(@Qualifier("aiEngineRestClient") RestClient aiEngineRestClient) {
        this.aiEngineRestClient = aiEngineRestClient;
    }

    public KnowledgeDocumentResponse ingest(UUID knowledgeBaseId, MultipartFile file, String embeddingModel) {
        if (file == null || file.isEmpty()) {
            throw new KnowledgeRequestRejectedException("Choose a non-empty text or Markdown document.");
        }
        if (file.getSize() > MAX_DOCUMENT_SIZE_BYTES) {
            throw new KnowledgeRequestRejectedException("Documents are limited to 5 MB per upload.");
        }

        String fileName = safeFileName(file.getOriginalFilename());
        String model = validateModelName(embeddingModel);

        try {
            KnowledgeEngineDocumentResponse response = aiEngineRestClient.post()
                    .uri("/api/v1/knowledge-bases/{id}/documents", knowledgeBaseId)
                    .contentType(MediaType.TEXT_PLAIN)
                    .header("X-Filename", fileName)
                    .header("X-Embedding-Model", model)
                    .body(file.getBytes())
                    .retrieve()
                    .body(KnowledgeEngineDocumentResponse.class);

            if (response == null) {
                throw new AiEngineUnavailableException();
            }
            return new KnowledgeDocumentResponse(
                    response.knowledgeBaseId(),
                    response.documentId(),
                    response.fileName(),
                    response.chunkCount(),
                    response.embeddingModel(),
                    response.vectorSize()
            );
        } catch (HttpClientErrorException exception) {
            throw new KnowledgeRequestRejectedException(
                    "The local Knowledge Engine rejected this document or embedding model."
            );
        } catch (IOException exception) {
            throw new KnowledgeRequestRejectedException("The uploaded document could not be read.", exception);
        } catch (RestClientException exception) {
            throw new AiEngineUnavailableException();
        }
    }

    public KnowledgeSearchResponse search(UUID knowledgeBaseId, KnowledgeSearchRequest request) {
        try {
            KnowledgeEngineSearchResponse response = aiEngineRestClient.post()
                    .uri("/api/v1/knowledge-bases/{id}/search", knowledgeBaseId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(KnowledgeEngineSearchResponse.class);
            if (response == null) {
                throw new AiEngineUnavailableException();
            }
            List<KnowledgeSearchResponse.SearchResult> results = response.results() == null
                    ? List.of()
                    : response.results().stream()
                            .map(item -> new KnowledgeSearchResponse.SearchResult(
                                    item.documentId(),
                                    item.fileName(),
                                    item.chunkIndex(),
                                    item.score(),
                                    item.text()
                            ))
                            .toList();
            return new KnowledgeSearchResponse(
                    response.knowledgeBaseId(),
                    response.query(),
                    response.embeddingModel(),
                    results
            );
        } catch (HttpClientErrorException exception) {
            throw new KnowledgeRequestRejectedException(
                    "The local Knowledge Engine rejected the search request. Check the embedding model and collection."
            );
        } catch (RestClientException exception) {
            throw new AiEngineUnavailableException();
        }
    }

    public KnowledgeChatResponse chat(UUID knowledgeBaseId, KnowledgeChatRequest request) {
        try {
            KnowledgeEngineChatResponse response = aiEngineRestClient.post()
                    .uri("/api/v1/knowledge-bases/{id}/chat", knowledgeBaseId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(KnowledgeEngineChatResponse.class);
            if (response == null) {
                throw new AiEngineUnavailableException();
            }
            List<KnowledgeChatResponse.Citation> citations = response.citations() == null
                    ? List.of()
                    : response.citations().stream()
                            .map(item -> new KnowledgeChatResponse.Citation(
                                    item.documentId(),
                                    item.fileName(),
                                    item.chunkIndex(),
                                    item.score(),
                                    item.excerpt()
                            ))
                            .toList();
            return new KnowledgeChatResponse(
                    response.knowledgeBaseId(),
                    response.query(),
                    response.answer(),
                    response.embeddingModel(),
                    response.generationModel(),
                    citations
            );
        } catch (HttpClientErrorException exception) {
            throw new KnowledgeRequestRejectedException(
                    "The local Knowledge Engine rejected the chat request. Check the embedding and generation models."
            );
        } catch (RestClientException exception) {
            throw new AiEngineUnavailableException();
        }
    }

    private String safeFileName(String originalName) {
        String normalized = originalName == null ? "" : originalName.replace('\\', '/');
        String fileName = normalized.substring(normalized.lastIndexOf('/') + 1);
        String lowerName = fileName.toLowerCase(Locale.ROOT);
        if (fileName.isBlank() || !(lowerName.endsWith(".txt") || lowerName.endsWith(".md"))) {
            throw new KnowledgeRequestRejectedException("Only .txt and .md documents are supported.");
        }
        if (fileName.length() > 180) {
            throw new KnowledgeRequestRejectedException("The document filename is too long.");
        }
        return fileName;
    }

    private String validateModelName(String modelName) {
        if (modelName == null || modelName.isBlank() || modelName.length() > 120
                || modelName.contains("\r") || modelName.contains("\n")) {
            throw new KnowledgeRequestRejectedException("A valid local embedding model name is required.");
        }
        return modelName.trim();
    }
}
