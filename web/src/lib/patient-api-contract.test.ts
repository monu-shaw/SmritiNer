import { describe, expect, it } from "vitest";
import { pairingCodeSchema } from "./patient-api-contract";
import { patientSyncSchema } from "./patient-sync-contract";

describe("patient pairing code contract", () => {
  it("normalizes valid alphanumeric codes to uppercase", () => {
    expect(pairingCodeSchema.parse("a7k9p2")).toBe("A7K9P2");
  });

  it("rejects codes with invalid length or characters", () => {
    expect(pairingCodeSchema.safeParse("A7K9P").success).toBe(false);
    expect(pairingCodeSchema.safeParse("A7K9 P").success).toBe(false);
  });
});

describe("patient sync contract", () => {
  const session = {
    idempotency_key: "3e129d15-3a38-429a-a460-0f5137fcb1c0",
    domain: "MEMORY",
    difficulty_level: 2,
    accuracy: 80,
    domain_score: 80,
    hints_used: 1,
    played_at: "2026-12-09T00:00:00.000Z",
  };
  const acknowledgement = {
    id: "f2a66770-cae4-435b-a96d-a324b3c5ef74",
    reminder_id: "515c7fc1-d9f8-4ec3-9d58-421919bc9860",
    completed_at: "2026-12-09T00:00:00.000Z",
  };

  it("accepts a bounded mixed batch with exact resource fields", () => {
    expect(patientSyncSchema.safeParse({
      game_sessions: [session],
      adaptive_parameters: [{ domain: "MEMORY", difficulty_level: 3 }],
      reminder_acknowledgements: [acknowledgement],
    }).success).toBe(true);
  });

  it("rejects invalid scores and repeated idempotency keys", () => {
    expect(patientSyncSchema.safeParse({ game_sessions: [{ ...session, accuracy: 101 }] }).success).toBe(false);
    expect(patientSyncSchema.safeParse({ game_sessions: [session, session] }).success).toBe(false);
  });

  it("rejects empty or oversized batches", () => {
    expect(patientSyncSchema.safeParse({}).success).toBe(false);
    expect(patientSyncSchema.safeParse({
      game_sessions: Array.from({ length: 101 }, (_, index) => ({
        ...session,
        idempotency_key: `00000000-0000-4000-8000-${String(index).padStart(12, "0")}`,
      })),
    }).success).toBe(false);
  });
});
