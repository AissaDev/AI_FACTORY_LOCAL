package io.aifactorylocal.api.knowledge;

import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/knowledge-bases")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    public KnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @PostMapping(value = "/{knowledgeBaseId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public KnowledgeDocumentResponse ingestDocument(
            @PathVariable UUID knowledgeBaseId,
            @RequestPart("file") MultipartFile file,
            @RequestParam(defaultValue = "nomic-embed-text") String embeddingModel
    ) {
        return knowledgeService.ingest(knowledgeBaseId, file, embeddingModel);
    }

    @PostMapping("/{knowledgeBaseId}/search")
    public KnowledgeSearchResponse search(
            @PathVariable UUID knowledgeBaseId,
            @Valid @RequestBody KnowledgeSearchRequest request
    ) {
        return knowledgeService.search(knowledgeBaseId, request);
    }

    @PostMapping("/{knowledgeBaseId}/chat")
    public KnowledgeChatResponse chat(
            @PathVariable UUID knowledgeBaseId,
            @Valid @RequestBody KnowledgeChatRequest request
    ) {
        return knowledgeService.chat(knowledgeBaseId, request);
    }
}
