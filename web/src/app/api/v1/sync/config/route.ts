import { NextResponse, type NextRequest } from "next/server";
import { createBearerSupabase } from "@/lib/supabase/bearer";
import { getSupabaseConfig } from "@/lib/supabase/env";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";

export async function GET(request: NextRequest) {
  if (!getSupabaseConfig().configured) {
    return NextResponse.json({ error: "Sync service is not configured." }, { status: 503 });
  }
  const auth = createBearerSupabase(request);
  if (!auth) return NextResponse.json({ error: "Bearer access token required." }, { status: 401 });
  const { data: authData, error: authError } = await auth.client.auth.getUser(auth.token);
  if (authError || !authData.user) {
    return NextResponse.json({ error: "Invalid or expired access token." }, { status: 401 });
  }

  const { data, error } = await auth.client.rpc("get_patient_sync_config");
  if (error || !data) {
    return NextResponse.json({ error: "No patient device is linked to this account." }, { status: 403 });
  }
  return NextResponse.json(data, {
    status: 200,
    headers: { "Cache-Control": "no-store" },
  });
}
