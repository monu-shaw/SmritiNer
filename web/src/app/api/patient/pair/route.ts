import { NextRequest, NextResponse } from "next/server";
import { z } from "zod";
import { serverErrorSummary } from "@/lib/server-error";
import { enforcePairingRateLimit, findPatientByCode, pairingCodeSchema, problem, readBoundedJson, serverUnavailable } from "@/lib/patient-api";

const requestSchema = z.object({ pairing_code: pairingCodeSchema }).strict();

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

export async function POST(request: NextRequest) {
  const rateLimitResponse = await enforcePairingRateLimit(request, "pair", 10);
  if (rateLimitResponse) return rateLimitResponse;

  const hasApiKey = Boolean(process.env.NEXT_PUBLIC_SUPABASE_URL);
  if (!hasApiKey) {
    console.warn("MY_API_KEY is missing in runtime environment");}
  if(!Boolean(process.env.SUPABASE_SECRET_KEY)) {
    console.warn("_KEY is missing in runtime environment");
  }

  const parsedBody = await readBoundedJson(request, 4096);
  if (parsedBody.error === "too_large") return problem(413, "Payload Too Large", "Pairing request must be no larger than 4 KB.", request.nextUrl.pathname);
  if (parsedBody.error) return problem(400, "Invalid Request", "Request body must be valid JSON.", request.nextUrl.pathname);

  const parsed = requestSchema.safeParse(parsedBody.body);
  if (!parsed.success) {
    return problem(400, "Invalid Pairing Code", "Provide a six-character alphanumeric pairing_code.", request.nextUrl.pathname);
  }

  try {
    const { patient } = await findPatientByCode(parsed.data.pairing_code);
    if (!patient) return problem(404, "Patient Not Found", "No patient matches this pairing code.", request.nextUrl.pathname);
    return NextResponse.json({
      patient: {
        id: patient.id,
        full_name: patient.full_name,
        preferred_language: patient.preferred_language,
        pairing_code: patient.pairing_code,
      },
    }, { headers: { "Cache-Control": "no-store" } });
  } catch (error) {
    if (error instanceof Error && error.message === "Supabase server secret is not configured.") {
      return serverUnavailable(request.nextUrl.pathname);
    }
    console.error("Patient pairing lookup failed", serverErrorSummary(error));
    return problem(500, "Internal Server Error", "The patient could not be looked up.", request.nextUrl.pathname);
  }
}
