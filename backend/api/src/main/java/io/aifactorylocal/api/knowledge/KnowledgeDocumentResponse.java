package io.aifactorylocal.api.knowledge;

import java.util.UUID;

public record KnowledgeDocumentResponse(
        UUID knowledgeBaseId,
        String documentId,
        String fileName,
        int chunkCount,
        String embeddingModel,
        int vectorSize
) {
}
