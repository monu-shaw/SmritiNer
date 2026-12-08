import { describe, expect, it } from "vitest";
import { syncRequestSchema } from "./contracts";

const gameEvent = {
  idempotencyKey: "3e129d15-3a38-429a-a460-0f5137fcb1c0",
  eventType: "game_session.completed",
  payload: {
    session_id: "b2a05507-553c-4c6c-97c0-48190eb485dd",
    domain: "Memory",
    correct_answers: 2,
    question_count: 3,
    completed_at_epoch_ms: 1796731200000,
  },
  createdAtEpochMillis: 1796731200000,
};

const reminderEvent = {
  idempotencyKey: "f2a66770-cae4-435b-a96d-a324b3c5ef74",
  eventType: "reminder.completed",
  payload: {
    log_id: "515c7fc1-d9f8-4ec3-9d58-421919bc9860",
    reminder_id: "medicine-morning",
    completed_at_epoch_ms: 1796731200000,
  },
  createdAtEpochMillis: 1796731200000,
};

describe("Android sync request contract", () => {
  it("accepts game session events written by the Room repository", () => {
    expect(syncRequestSchema.safeParse({ events: [gameEvent] }).success).toBe(true);
  });

  it("accepts reminder completion events written by the Room repository", () => {
    expect(syncRequestSchema.safeParse({ events: [reminderEvent] }).success).toBe(true);
  });

  it("rejects impossible game scores", () => {
    const invalid = { ...gameEvent, payload: { ...gameEvent.payload, correct_answers: 4 } };
    expect(syncRequestSchema.safeParse({ events: [invalid] }).success).toBe(false);
  });

  it("rejects unknown event types and empty batches", () => {
    expect(syncRequestSchema.safeParse({ events: [{ ...gameEvent, eventType: "unknown" }] }).success).toBe(false);
    expect(syncRequestSchema.safeParse({ events: [] }).success).toBe(false);
  });

  it("caps batches at 100 events", () => {
    const batch = Array.from({ length: 101 }, (_, index) => ({
      ...gameEvent,
      idempotencyKey: `${String(index).padStart(8, "0")}-3a38-429a-a460-0f5137fcb1c0`,
    }));
    expect(syncRequestSchema.safeParse({ events: batch }).success).toBe(false);
  });
});
