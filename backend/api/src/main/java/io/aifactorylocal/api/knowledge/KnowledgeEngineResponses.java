package io.aifactorylocal.api.knowledge;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.UUID;

record KnowledgeEngineDocumentResponse(
        @JsonProperty("knowledge_base_id") UUID knowledgeBaseId,
        @JsonProperty("document_id") String documentId,
        @JsonProperty("file_name") String fileName,
        @JsonProperty("chunk_count") int chunkCount,
        @JsonProperty("embedding_model") String embeddingModel,
        @JsonProperty("vector_size") int vectorSize
) {
}

record KnowledgeEngineSearchResponse(
        @JsonProperty("knowledge_base_id") UUID knowledgeBaseId,
        String query,
        @JsonProperty("embedding_model") String embeddingModel,
        List<KnowledgeEngineSearchResult> results
) {
}

record KnowledgeEngineSearchResult(
        @JsonProperty("document_id") String documentId,
        @JsonProperty("file_name") String fileName,
        @JsonProperty("chunk_index") int chunkIndex,
        double score,
        String text
) {
}

record KnowledgeEngineChatResponse(
        @JsonProperty("knowledge_base_id") UUID knowledgeBaseId,
        String query,
        String answer,
        @JsonProperty("embedding_model") String embeddingModel,
        @JsonProperty("generation_model") String generationModel,
        List<KnowledgeEngineCitation> citations
) {
}

record KnowledgeEngineCitation(
        @JsonProperty("document_id") String documentId,
        @JsonProperty("file_name") String fileName,
        @JsonProperty("chunk_index") int chunkIndex,
        double score,
        String excerpt
) {
}
