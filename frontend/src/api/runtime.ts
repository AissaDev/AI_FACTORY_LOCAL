import { API_BASE_URL } from "./config";

export interface OllamaRuntimeStatus {
  runtime: string;
  connected: boolean;
  modelCount: number;
  checkedAt: string;
}

export interface OllamaModel {
  name: string;
  model: string;
  modifiedAt: string;
  size: number;
  digest: string;
}

async function ensureSuccess(response: Response): Promise<void> {
  if (response.ok) return;
  try {
    const body = (await response.json()) as { detail?: string; title?: string };
    throw new Error(body.detail ?? body.title ?? `Request failed (${response.status})`);
  } catch (error) {
    if (error instanceof Error) throw error;
    throw new Error(`Request failed (${response.status})`);
  }
}

export async function getOllamaStatus(): Promise<OllamaRuntimeStatus> {
  const response = await fetch(`${API_BASE_URL}/model-runtimes/ollama/status`);
  await ensureSuccess(response);
  return (await response.json()) as OllamaRuntimeStatus;
}

export async function listOllamaModels(): Promise<OllamaModel[]> {
  const response = await fetch(`${API_BASE_URL}/model-runtimes/ollama/models`);
  await ensureSuccess(response);
  return (await response.json()) as OllamaModel[];
}
