import { describe, expect, it } from "vitest";
import { serverErrorSummary } from "./server-error";

describe("server error diagnostics", () => {
  it("preserves plain Supabase error codes and messages", () => {
    expect(serverErrorSummary({ code: "42703", message: "column patients.baseline_score does not exist", details: "private" }))
      .toEqual({ code: "42703", message: "column patients.baseline_score does not exist" });
  });
  it("handles Error instances and unknown thrown values", () => {
    expect(serverErrorSummary(new Error("fetch failed"))).toEqual({ message: "fetch failed" });
    expect(serverErrorSummary(null)).toEqual({ message: "Unknown server error" });
    expect(serverErrorSummary("secret")).toEqual({ message: "Unknown server error" });
  });
  it("redacts credentials, URLs and pairing codes without logging extra fields", () => {
    const result = serverErrorSummary({ message: "A7K9P2 sb_secret_example Bearer private https://example.com/private", token: "private" });
    expect(result.message).not.toMatch(/A7K9P2|sb_secret_example|Bearer private|example.com/);
    expect(Object.keys(result)).toEqual(["message"]);
  });
  it("bounds messages and rejects arbitrary code fields", () => {
    expect(serverErrorSummary({ code: "unsafe\ncode", message: "x".repeat(1000) }).message).toHaveLength(500);
    expect(serverErrorSummary({ code: "unsafe\ncode" }).code).toBeUndefined();
  });
});
