import { z } from "zod";
import { gameDomainSchema } from "./patient-api-contract";
import { gameModes, gameModeIds } from "./game-modes";

const gameSessionSchema = z.object({
  idempotency_key: z.string().uuid(),
  domain: gameDomainSchema,
  game_mode: z.enum(gameModeIds).nullable().optional(),
  latency_ms: z.number().int().min(0).max(Number.MAX_SAFE_INTEGER).nullable().optional(),
  difficulty_level: z.number().int().min(1).max(10),
  accuracy: z.number().min(0).max(100),
  domain_score: z.number().min(0).max(100),
  hints_used: z.number().int().min(0),
  played_at: z.string().datetime({ offset: true }),
}).strict().refine((session) => !session.game_mode || gameModes.some((game) => game.id === session.game_mode && game.domain === session.domain), {
  message: "Game mode must belong to the supplied domain.", path: ["game_mode"],
});

const adaptiveParameterSchema = z.object({
  domain: gameDomainSchema,
  difficulty_level: z.number().int().min(1).max(10),
}).strict();

const reminderAcknowledgementSchema = z.object({
  id: z.string().uuid(),
  reminder_id: z.string().uuid(),
  completed_at: z.string().datetime({ offset: true }),
}).strict();

function uniqueBy<T>(items: T[], key: (item: T) => string) {
  return new Set(items.map(key)).size === items.length;
}

export const patientSyncSchema = z.object({
  game_sessions: z.array(gameSessionSchema).max(100).default([]),
  adaptive_parameters: z.array(adaptiveParameterSchema).max(100).default([]),
  reminder_acknowledgements: z.array(reminderAcknowledgementSchema).max(100).default([]),
}).strict().superRefine((batch, context) => {
  const total = batch.game_sessions.length + batch.adaptive_parameters.length + batch.reminder_acknowledgements.length;
  if (total < 1 || total > 100) {
    context.addIssue({ code: z.ZodIssueCode.custom, message: "A sync batch must contain between 1 and 100 records." });
  }
  if (!uniqueBy(batch.game_sessions, (session) => session.idempotency_key)) {
    context.addIssue({ code: z.ZodIssueCode.custom, path: ["game_sessions"], message: "Game session idempotency keys must be unique in a batch." });
  }
  if (!uniqueBy(batch.adaptive_parameters, (parameter) => parameter.domain)) {
    context.addIssue({ code: z.ZodIssueCode.custom, path: ["adaptive_parameters"], message: "Adaptive domains must be unique in a batch." });
  }
  if (!uniqueBy(batch.reminder_acknowledgements, (log) => log.id)) {
    context.addIssue({ code: z.ZodIssueCode.custom, path: ["reminder_acknowledgements"], message: "Reminder acknowledgement IDs must be unique in a batch." });
  }
});

export type PatientSyncBatch = z.infer<typeof patientSyncSchema>;
