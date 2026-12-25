import { API_BASE_URL } from "./config";

export interface DataColumnProfile {
  name: string;
  inferredType: string;
  nullCount: number;
  distinctCount: number;
  detectedPiiTypes: string[];
  maskedValuesCount: number;
}

export interface DataPreparationResult {
  fileName: string;
  rowCount: number;
  columnCount: number;
  maskedCellCount: number;
  columns: DataColumnProfile[];
  warnings: string[];
  anonymizedCsv: string;
}

async function readError(response: Response): Promise<string> {
  try {
    const body = (await response.json()) as { detail?: string; title?: string };
    return body.detail ?? body.title ?? `Request failed (${response.status})`;
  } catch {
    return `Request failed (${response.status})`;
  }
}

export async function prepareCsv(file: File): Promise<DataPreparationResult> {
  const formData = new FormData();
  formData.append("file", file, file.name);

  const response = await fetch(`${API_BASE_URL}/data/prepare`, {
    method: "POST",
    body: formData,
  });

  if (!response.ok) {
    throw new Error(await readError(response));
  }

  return (await response.json()) as DataPreparationResult;
}
