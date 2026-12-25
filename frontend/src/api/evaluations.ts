import { API_BASE_URL } from "./config";

export interface EvaluationCaseInput {
  prompt: string;
  referenceAnswer: string;
}

export interface EvaluationCaseResult {
  caseNumber: number;
  prompt: string;
  referenceAnswer: string;
  generatedAnswer: string;
  exactMatch: boolean;
  tokenF1: number;
  durationMs: number;
  promptTokenCount: number | null;
  generatedTokenCount: number | null;
}

export interface ModelEvaluationResult {
  model: string;
  results: EvaluationCaseResult[];
  summary: {
    totalCases: number;
    exactMatches: number;
    exactMatchRate: number;
    meanTokenF1: number;
    averageLatencyMs: number;
    totalGeneratedTokens: number;
  };
}

async function readError(response: Response): Promise<string> {
  try {
    const body = (await response.json()) as { detail?: string; title?: string };
    return body.detail ?? body.title ?? `Request failed (${response.status})`;
  } catch {
    return `Request failed (${response.status})`;
  }
}

export async function runModelEvaluation(payload: {
  model: string;
  cases: EvaluationCaseInput[];
  temperature?: number;
  numPredict?: number;
}): Promise<ModelEvaluationResult> {
  const response = await fetch(`${API_BASE_URL}/evaluations/run`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      model: payload.model,
      cases: payload.cases,
      temperature: payload.temperature ?? 0.2,
      numPredict: payload.numPredict ?? 256,
    }),
  });

  if (!response.ok) {
    throw new Error(await readError(response));
  }
  return (await response.json()) as ModelEvaluationResult;
}
