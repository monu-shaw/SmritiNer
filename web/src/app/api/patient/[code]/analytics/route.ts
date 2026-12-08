import { NextRequest, NextResponse } from "next/server";
import { buildPatientAnalytics, type PatientScore } from "@/lib/patient-analytics";
import { enforcePairingRateLimit, findPatientByCode, pairingCodeSchema, problem, serverUnavailable } from "@/lib/patient-api";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

export async function GET(request: NextRequest, { params }: { params: Promise<{ code: string }> }) {
  const { code: rawCode } = await params;
  const parsedCode = pairingCodeSchema.safeParse(rawCode);
  if (!parsedCode.success) return problem(404, "Patient Not Found", "No patient matches this pairing code.", request.nextUrl.pathname);
  const rateLimitResponse = await enforcePairingRateLimit(request, `analytics:${parsedCode.data}`, 120);
  if (rateLimitResponse) return rateLimitResponse;

  try {
    const { supabase, patient } = await findPatientByCode(parsedCode.data);
    if (!patient) return problem(404, "Patient Not Found", "No patient matches this pairing code.", request.nextUrl.pathname);

    const sessions: PatientScore[] = [];
    for (let offset = 0; ; offset += 1000) {
      const { data, error } = await supabase.from("game_sessions")
        .select("id, domain, game_mode, difficulty_level, latency_ms, domain_score, played_at")
        .eq("patient_id", patient.id)
        .order("played_at", { ascending: true })
        .range(offset, offset + 999);
      if (error) throw error;
      sessions.push(...(data ?? []));
      if ((data?.length ?? 0) < 1000) break;
    }

    return NextResponse.json(buildPatientAnalytics(
      patient.baseline_score === null ? null : Number(patient.baseline_score),
      sessions,
    ), { headers: { "Cache-Control": "no-store" } });
  } catch (error) {
    if (error instanceof Error && error.message === "Supabase server secret is not configured.") {
      return serverUnavailable(request.nextUrl.pathname);
    }
    console.error("Patient analytics lookup failed", error instanceof Error ? error.message : "unknown error");
    return problem(500, "Internal Server Error", "Patient analytics could not be loaded.", request.nextUrl.pathname);
  }
}
