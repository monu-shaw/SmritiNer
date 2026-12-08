import { createClient } from "@supabase/supabase-js";
import type { NextRequest } from "next/server";
import { getSupabaseConfig } from "./env";

export function createBearerSupabase(request: NextRequest) {
  const { url, key, configured } = getSupabaseConfig();
  const match = request.headers.get("authorization")?.match(/^Bearer\s+(.+)$/i);
  if (!configured || !url || !key || !match?.[1]) return null;

  const token = match[1];
  const client = createClient(url, key, {
    auth: { autoRefreshToken: false, persistSession: false },
    global: { headers: { Authorization: `Bearer ${token}` } },
  });
  return { client, token };
}
