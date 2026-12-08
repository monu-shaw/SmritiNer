import { describe, it, expect } from "vitest";
import { gameModes, gameModeName, resolveGameMode } from "./game-modes";
import { buildPatientAnalytics } from "./patient-analytics";
import { patientSyncSchema } from "./patient-sync-contract";

const session = { idempotency_key: "3e129d15-3a38-429a-a460-0f5137fcb1c0", domain: "MEMORY", difficulty_level: 2,
  accuracy: 100, domain_score: 100, hints_used: 0, played_at: "2026-12-09T00:00:00.000Z" };
describe("per-game sync and analytics", () => {
  it("accepts and preserves all eight compatible game identifiers and latency", () => {
    for (const game of gameModes) {
      const parsed = patientSyncSchema.parse({ game_sessions: [{ ...session, domain: game.domain, game_mode: game.id, latency_ms: 1200 }] });
      expect(parsed.game_sessions[0].game_mode).toBe(game.id);
      expect(parsed.game_sessions[0].latency_ms).toBe(1200);
    }
  });
  it("keeps older clients compatible without inventing Memory identifiers", () => {
    expect(patientSyncSchema.safeParse({ game_sessions: [session] }).success).toBe(true);
    expect(patientSyncSchema.safeParse({ game_sessions: [{ ...session, game_mode: null, latency_ms: null }] }).success).toBe(true);
    expect(resolveGameMode("MEMORY")).toBe("LEGACY_MEMORY");
    expect(resolveGameMode("Daily routine")).toBe("ROUTINE");
    expect(gameModeName("FAMILY_FACE")).toBe("Identify Family");
  });
  it("rejects incompatible, unknown, negative and fractional metadata", () => {
    for (const fields of [{ game_mode: "ATTENTION" }, { game_mode: "UNKNOWN" }, { latency_ms: -1 }, { latency_ms: 1.5 }, { latency_ms: Number.MAX_SAFE_INTEGER + 1 }]) {
      expect(patientSyncSchema.safeParse({ game_sessions: [{ ...session, ...fields }] }).success).toBe(false);
    }
  });
  it("separates all games, legacy history, played level and latency while retaining domain totals", () => {
    const scores = gameModes.map((game) => ({ ...session, domain: game.domain, game_mode: game.id, latency_ms: 1200 }));
    const analytics = buildPatientAnalytics(null, [...scores, session]);
    for (const game of gameModes) {
      expect(analytics.games[game.id]).toHaveLength(1);
      expect(analytics.games[game.id][0].difficulty_level).toBe(2);
      expect(analytics.games[game.id][0].latency_ms).toBe(1200);
    }
    expect(analytics.games.LEGACY_MEMORY).toHaveLength(1);
    expect(analytics.domains.MEMORY).toHaveLength(5);
    expect(buildPatientAnalytics(null, []).games.NBACK_PICTURES_1).toEqual([]);
  });
});
