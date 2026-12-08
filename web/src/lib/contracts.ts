import { z } from "zod";

const eventBase = {
  idempotencyKey: z.string().uuid(),
  createdAtEpochMillis: z.number().int().positive().max(253402300799999),
};

const gameSessionPayload = z.object({
  session_id: z.string().uuid(),
  domain: z.enum(["Memory", "Attention", "Daily routine", "Patterns"]),
  correct_answers: z.number().int().min(0).max(100),
  question_count: z.number().int().min(1).max(100),
  completed_at_epoch_ms: z.number().int().positive().max(253402300799999),
}).strict().refine((payload) => payload.correct_answers <= payload.question_count);

const reminderPayload = z.object({
  log_id: z.string().uuid(),
  reminder_id: z.string().min(1).max(120),
  completed_at_epoch_ms: z.number().int().positive().max(253402300799999),
}).strict();

export const syncEventSchema = z.discriminatedUnion("eventType", [
  z.object({ ...eventBase, eventType: z.literal("game_session.completed"), payload: gameSessionPayload }),
  z.object({ ...eventBase, eventType: z.literal("reminder.completed"), payload: reminderPayload }),
]);

export const syncRequestSchema = z.object({
  events: z.array(syncEventSchema).min(1).max(100),
});

export type SyncEvent = z.infer<typeof syncEventSchema>;

export type SyncConfig = {
  patientId: string;
  reminders: Array<{
    id: string;
    title: string;
    details: string;
    category: string;
    localTime: string;
    locale: string;
    active: boolean;
  }>;
  adaptiveParameters: Array<{
    domain: string;
    difficultyLevel: number;
    updatedAt: string;
  }>;
};
