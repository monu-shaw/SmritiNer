import { NextResponse, type NextRequest } from "next/server";
import { syncRequestSchema } from "@/lib/contracts";
import { createBearerSupabase } from "@/lib/supabase/bearer";
import { getSupabaseConfig } from "@/lib/supabase/env";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

export async function POST(request: NextRequest) {
  if (!getSupabaseConfig().configured) {
    return NextResponse.json({ error: "Sync service is not configured." }, { status: 503 });
  }
  const contentLength = Number(request.headers.get("content-length") ?? 0);
  if (contentLength > 512_000) {
    return NextResponse.json({ error: "Request is too large." }, { status: 413 });
  }

  const auth = createBearerSupabase(request);
  if (!auth) return NextResponse.json({ error: "Bearer access token required." }, { status: 401 });
  const { data: authData, error: authError } = await auth.client.auth.getUser(auth.token);
  if (authError || !authData.user) {
    return NextResponse.json({ error: "Invalid or expired access token." }, { status: 401 });
  }

  let body: unknown;
  try {
    const reader = request.body?.getReader();
    if (!reader) return NextResponse.json({ error: "Request body is required." }, { status: 400 });
    const chunks: Uint8Array[] = [];
    let byteCount = 0;
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      byteCount += value.byteLength;
      if (byteCount > 512_000) {
        await reader.cancel();
        return NextResponse.json({ error: "Request is too large." }, { status: 413 });
      }
      chunks.push(value);
    }
    const rawBody = Buffer.concat(chunks.map((chunk) => Buffer.from(chunk))).toString("utf8");
    body = JSON.parse(rawBody);
  } catch {
    return NextResponse.json({ error: "Request body must be valid JSON." }, { status: 400 });
  }
  const parsed = syncRequestSchema.safeParse(body);
  if (!parsed.success) {
    return NextResponse.json({ error: "Invalid sync event batch.", details: parsed.error.flatten() }, { status: 400 });
  }

  const { data, error } = await auth.client.rpc("sync_patient_events", {
    p_events: parsed.data.events,
  });
  if (error) {
    return NextResponse.json({ error: "Events could not be accepted for this device." }, { status: 403 });
  }

  return NextResponse.json(data, {
    status: 200,
    headers: { "Cache-Control": "no-store" },
  });
}
