import { API_BASE_URL } from "./config";

export interface KnowledgeDocumentResult {
  knowledgeBaseId: string;
  documentId: string;
  fileName: string;
  chunkCount: number;
  embeddingModel: string;
  vectorSize: number;
}

export interface KnowledgeSearchResult {
  documentId: string;
  fileName: string;
  chunkIndex: number;
  score: number;
  text: string;
}

export interface KnowledgeSearchResponse {
  knowledgeBaseId: string;
  query: string;
  embeddingModel: string;
  results: KnowledgeSearchResult[];
}

export interface KnowledgeCitation {
  documentId: string;
  fileName: string;
  chunkIndex: number;
  score: number;
  excerpt: string;
}

export interface KnowledgeChatResponse {
  knowledgeBaseId: string;
  query: string;
  answer: string;
  embeddingModel: string;
  generationModel: string;
  citations: KnowledgeCitation[];
}

async function readError(response: Response): Promise<string> {
  try {
    const body = (await response.json()) as { detail?: string; title?: string };
    return body.detail ?? body.title ?? \`Request failed (\${response.status})\`;
  } catch {
    return \`Request failed (\${response.status})\`;
  }
}

export async function uploadKnowledgeDocument(
  knowledgeBaseId: string,
  file: File,
  embeddingModel: string,
): Promise<KnowledgeDocumentResult> {
  const formData = new FormData();
  formData.append("file", file, file.name);

  const response = await fetch(
    \`\${API_BASE_URL}/knowledge-bases/\${encodeURIComponent(knowledgeBaseId)}/documents?embeddingModel=\${encodeURIComponent(embeddingModel)}\`,
    { method: "POST", body: formData },
  );

  if (!response.ok) {
    throw new Error(await readError(response));
  }
  return (await response.json()) as KnowledgeDocumentResult;
}

export async function searchKnowledgeBase(payload: {
  knowledgeBaseId: string;
  query: string;
  embeddingModel: string;
  topK?: number;
}): Promise<KnowledgeSearchResponse> {
  const response = await fetch(
    \`\${API_BASE_URL}/knowledge-bases/\${encodeURIComponent(payload.knowledgeBaseId)}/search\`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        query: payload.query,
        embeddingModel: payload.embeddingModel,
        topK: payload.topK ?? 5,
      }),
    },
  );

  if (!response.ok) {
    throw new Error(await readError(response));
  }
  return (await response.json()) as KnowledgeSearchResponse;
}

export async function chatWithKnowledgeBase(payload: {
  knowledgeBaseId: string;
  query: string;
  embeddingModel: string;
  generationModel: string;
  topK?: number;
  temperature?: number;
}): Promise<KnowledgeChatResponse> {
  const response = await fetch(
    \`\${API_BASE_URL}/knowledge-bases/\${encodeURIComponent(payload.knowledgeBaseId)}/chat\`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        query: payload.query,
        embeddingModel: payload.embeddingModel,
        generationModel: payload.generationModel,
        topK: payload.topK ?? 5,
        temperature: payload.temperature ?? 0.2,
      }),
    },
  );

  if (!response.ok) {
    throw new Error(await readError(response));
  }
  return (await response.json()) as KnowledgeChatResponse;
}
