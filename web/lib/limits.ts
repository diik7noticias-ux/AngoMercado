export const TEXT_LIMITS = {
  SEARCH_MAX: 80,
  COMMENT_NAME_MIN: 2,
  COMMENT_NAME_MAX: 40,
  COMMENT_TEXT_MIN: 2,
  COMMENT_TEXT_MAX: 400,
  REPORT_REASON_MAX: 100,
  REPORT_DETAILS_MAX: 400,
  SUGGESTION_SUBJECT_MIN: 3,
  SUGGESTION_SUBJECT_MAX: 80,
  SUGGESTION_DETAILS_MIN: 10,
  SUGGESTION_DETAILS_MAX: 600,
  SUGGESTION_NAME_MIN: 2,
  SUGGESTION_NAME_MAX: 40,
} as const;

export const ALLOWED_REPORT_REASONS = [
  "Burla ou fraude",
  "Conteúdo impróprio ou ofensivo",
  "Informação falsa ou enganosa",
  "Spam ou duplicado",
  "Produto/serviço proibido",
  "Outro motivo",
] as const;

/**
 * Remove caracteres de controlo invisíveis e normaliza espaços excessivos.
 */
export function sanitizeSingleLine(raw: unknown, maxLen: number): string {
  if (typeof raw !== "string") return "";
  return raw
    .replace(/[\u0000-\u001F\u007F]/g, " ")
    .replace(/\s+/g, " ")
    .trim()
    .slice(0, maxLen);
}

/**
 * Sanitiza texto multilinha preservando quebras de linha simples.
 */
export function sanitizeMultiLine(raw: unknown, maxLen: number): string {
  if (typeof raw !== "string") return "";
  return raw
    .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, "")
    .replace(/\r\n/g, "\n")
    .replace(/\n{3,}/g, "\n\n")
    .trim()
    .slice(0, maxLen);
}
