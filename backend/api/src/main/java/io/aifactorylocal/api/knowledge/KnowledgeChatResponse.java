package io.aifactorylocal.api.knowledge;

import java.util.List;
import java.util.UUID;

public record KnowledgeChatResponse(
        UUID knowledgeBaseId,
        String query,
        String answer,
        String embeddingModel,
        String generationModel,
        List<Citation> citations
) {
    public record Citation(
            String documentId,
            String fileName,
            int chunkIndex,
            double score,
            String excerpt
    ) {
    }
}
