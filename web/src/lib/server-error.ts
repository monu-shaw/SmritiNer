/** Keep database diagnostics server-side; never serialize the whole error/request. */
export function serverErrorSummary(error: unknown): { code?: string; message: string } {
  if (!error || typeof error !== "object") return { message: "Unknown server error" };
  const value = error as { code?: unknown; message?: unknown };
  const code = typeof value.code === "string" && /^[A-Za-z0-9_-]{1,32}$/.test(value.code)
    ? value.code : undefined;
  const message = typeof value.message === "string" ? value.message
    .replace(/https?:\/\/[^\s]+/gi, "[redacted URL]")
    .replace(/\b(?:sb_secret_|sb_publishable_|AIza|ghp_|github_pat_)[A-Za-z0-9_-]+/g, "[redacted credential]")
    .replace(/\beyJ[A-Za-z0-9_-]*\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\b/g, "[redacted token]")
    .replace(/\bBearer\s+\S+/gi, "Bearer [redacted]")
    .replace(/\b[A-Z0-9]{6}\b/g, "[redacted code]")
    .replace(/[\r\n\t]/g, " ").slice(0, 500) : "Unknown server error";
  return { ...(code ? { code } : {}), message };
}
