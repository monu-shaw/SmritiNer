import { NextRequest, NextResponse } from "next/server";
import { enforcePairingRateLimit, findPatientByCode, pairingCodeSchema, problem, serverUnavailable } from "@/lib/patient-api";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

export async function GET(request: NextRequest, { params }: { params: Promise<{ code: string }> }) {
  const { code: rawCode } = await params;
  const parsedCode = pairingCodeSchema.safeParse(rawCode);
  if (!parsedCode.success) return problem(404, "Patient Not Found", "No patient matches this pairing code.", request.nextUrl.pathname);
  const rateLimitResponse = await enforcePairingRateLimit(request, `bundle:${parsedCode.data}`, 120);
  if (rateLimitResponse) return rateLimitResponse;

  try {
    const { supabase, patient } = await findPatientByCode(parsedCode.data);
    if (!patient) return problem(404, "Patient Not Found", "No patient matches this pairing code.", request.nextUrl.pathname);

    const [remindersResult, configsResult, cardsResult] = await Promise.all([
      supabase.from("reminders").select("*").eq("patient_id", patient.id).eq("is_active", true).order("time_hhmm"),
      supabase.from("game_configs").select("*").eq("patient_id", patient.id).order("domain"),
      supabase.from("family_cards").select("id, patient_id, image_url, person_name, relationship, distractor_options, created_at").eq("patient_id", patient.id).order("created_at"),
    ]);
    const queryError = remindersResult.error ?? configsResult.error ?? cardsResult.error;
    if (queryError) throw queryError;

    const familyCards = await Promise.all((cardsResult.data ?? []).map(async (card) => {
      const { data, error } = await supabase.storage.from("family-photos").createSignedUrl(card.image_url, 3600);
      if (error || !data?.signedUrl) throw error ?? new Error("Family photo URL could not be created.");
      return { ...card, image_url: data.signedUrl };
    }));

    return NextResponse.json({
      patient: {
        id: patient.id,
        full_name: patient.full_name,
        preferred_language: patient.preferred_language,
      },
      reminders: remindersResult.data ?? [],
      game_configs: configsResult.data ?? [],
      family_cards: familyCards,
    }, { headers: { "Cache-Control": "no-store" } });
  } catch (error) {
    if (error instanceof Error && error.message === "Supabase server secret is not configured.") {
      return serverUnavailable(request.nextUrl.pathname);
    }
    console.error("Patient bundle lookup failed", error instanceof Error ? error.message : "unknown error");
    return problem(500, "Internal Server Error", "The offline patient bundle could not be loaded.", request.nextUrl.pathname);
  }
}
