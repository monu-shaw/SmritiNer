import { describe, expect, it } from "vitest";
import { buildPatientAnalytics, type PatientScore } from "./patient-analytics";

const scores: PatientScore[] = [
  { id: "1", domain: "MEMORY", domain_score: 90, played_at: "2026-12-01T10:00:00Z" },
  { id: "2", domain: "ATTENTION", domain_score: 70, played_at: "2026-12-02T10:00:00Z" },
  { id: "3", domain: "MEMORY", domain_score: 80, played_at: "2026-12-03T10:00:00Z" },
  { id: "4", domain: "PATTERN", domain_score: 75, played_at: "2026-12-04T10:00:00Z" },
];

describe("patient score analytics", () => {
  it("computes the latest three-session average and 15 percent decline threshold", () => {
    const analytics = buildPatientAnalytics(90, scores);
    expect(analytics.recent_three_session_average).toBe(75);
    expect(analytics.decline_alert).toBe(true);
  });

  it("does not alert without three scores or a usable baseline", () => {
    expect(buildPatientAnalytics(80, scores.slice(0, 2)).decline_alert).toBe(false);
    expect(buildPatientAnalytics(null, scores).decline_alert).toBe(false);
    expect(buildPatientAnalytics(0, scores).decline_alert).toBe(false);
  });

  it("uses the exact 15 percent threshold and normalizes legacy domain labels", () => {
    const thresholdScores = [
      { domain: "Memory", domain_score: 85, played_at: "2026-12-01T10:00:00Z" },
      { domain: "Daily routine", domain_score: 85, played_at: "2026-12-02T10:00:00Z" },
      { domain: "PATTERN", domain_score: 85, played_at: "2026-12-03T10:00:00Z" },
    ];
    expect(buildPatientAnalytics(100, thresholdScores).decline_alert).toBe(true);
    expect(buildPatientAnalytics(100, thresholdScores.map((item) => ({ ...item, domain_score: 86 }))).decline_alert).toBe(false);
    expect(buildPatientAnalytics(null, thresholdScores).domains.ROUTINE).toHaveLength(1);
  });

  it("returns chronological score series for each domain", () => {
    const analytics = buildPatientAnalytics(80, scores);
    expect(analytics.domains.MEMORY.map((score) => score.domain_score)).toEqual([90, 80]);
    expect(analytics.domains.ATTENTION).toHaveLength(1);
    expect(analytics.domains.FAMILY_FACE).toEqual([]);
  });
});
