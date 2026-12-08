import { NextRequest, NextResponse } from "next/server";
import { enforcePairingRateLimit, findPatientByCode, pairingCodeSchema, problem, readBoundedJson, serverUnavailable } from "@/lib/patient-api";
import { patientSyncSchema } from "@/lib/patient-sync-contract";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

export async function POST(request: NextRequest, { params }: { params: Promise<{ code: string }> }) {
  const { code: rawCode } = await params;
  const parsedCode = pairingCodeSchema.safeParse(rawCode);
  if (!parsedCode.success) return problem(404, "Patient Not Found", "No patient matches this pairing code.", request.nextUrl.pathname);
  const rateLimitResponse = await enforcePairingRateLimit(request, `sync:${parsedCode.data}`, 120);
  if (rateLimitResponse) return rateLimitResponse;

  const parsedBody = await readBoundedJson(request, 512_000);
  if (parsedBody.error === "too_large") return problem(413, "Payload Too Large", "Sync request must be no larger than 512 KB.", request.nextUrl.pathname);
  if (parsedBody.error) return problem(400, "Invalid Request", "Request body must be valid JSON.", request.nextUrl.pathname);

  const parsed = patientSyncSchema.safeParse(parsedBody.body);
  if (!parsed.success) {
    return problem(400, "Invalid Sync Batch", "The sync batch must contain valid records and no more than 100 items.", request.nextUrl.pathname);
  }

  try {
    const { supabase, patient } = await findPatientByCode(parsedCode.data);
    if (!patient) return problem(404, "Patient Not Found", "No patient matches this pairing code.", request.nextUrl.pathname);

    const acknowledgements = parsed.data.reminder_acknowledgements;
    if (acknowledgements.length) {
      const reminderIds = [...new Set(acknowledgements.map((item) => item.reminder_id))];
      const { data: reminders, error } = await supabase
        .from("reminders")
        .select("id")
        .eq("patient_id", patient.id)
        .in("id", reminderIds);
      if (error) throw error;
      if ((reminders?.length ?? 0) !== reminderIds.length) {
        return problem(422, "Invalid Reminder", "Every acknowledgement must refer to a reminder belonging to this patient.", request.nextUrl.pathname);
      }
    }

    const accepted = { game_sessions: 0, adaptive_parameters: 0, reminder_acknowledgements: 0 };
    if (parsed.data.game_sessions.length) {
      const rows = parsed.data.game_sessions.map((session) => ({ ...session, patient_id: patient.id }));
      const { data, error } = await supabase.from("game_sessions")
        .upsert(rows, { onConflict: "idempotency_key", ignoreDuplicates: true })
        .select("idempotency_key");
      if (error) throw error;
      accepted.game_sessions = data?.length ?? 0;
    }
    if (parsed.data.adaptive_parameters.length) {
      const rows = parsed.data.adaptive_parameters.map((parameter) => ({ ...parameter, patient_id: patient.id, updated_at: new Date().toISOString() }));
      const { data, error } = await supabase.from("adaptive_parameters")
        .upsert(rows, { onConflict: "patient_id,domain" })
        .select("domain");
      if (error) throw error;
      accepted.adaptive_parameters = data?.length ?? 0;
    }
    if (acknowledgements.length) {
      const rows = acknowledgements.map((log) => ({ ...log, patient_id: patient.id }));
      const { data, error } = await supabase.from("reminder_logs")
        .upsert(rows, { onConflict: "id", ignoreDuplicates: true })
        .select("id");
      if (error) throw error;
      accepted.reminder_acknowledgements = data?.length ?? 0;
    }

    return NextResponse.json({ patient_id: patient.id, accepted }, { headers: { "Cache-Control": "no-store" } });
  } catch (error) {
    if (error instanceof Error && error.message === "Supabase server secret is not configured.") {
      return serverUnavailable(request.nextUrl.pathname);
    }
    console.error("Patient sync failed", error instanceof Error ? error.message : "unknown error");
    return problem(500, "Internal Server Error", "Some sync records could not be saved. Retry the idempotent batch.", request.nextUrl.pathname);
  }
}
