package io.aifactorylocal.api.knowledge;

import java.util.List;
import java.util.UUID;

public record KnowledgeSearchResponse(
        UUID knowledgeBaseId,
        String query,
        String embeddingModel,
        List<SearchResult> results
) {
    public record SearchResult(
            String documentId,
            String fileName,
            int chunkIndex,
            double score,
            String text
    ) {
    }
}
