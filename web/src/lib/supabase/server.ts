import { createServerClient } from "@supabase/ssr";
import { cookies } from "next/headers";
import { getSupabaseConfig } from "./env";

export async function createServerSupabase() {
  const { url, key, configured } = getSupabaseConfig();
  if (!configured || !url || !key) {
    throw new Error("Supabase is not configured. Copy .env.example to .env.local and set the project URL and anon key.");
  }

  const cookieStore = await cookies();
  return createServerClient(url, key, {
    cookies: {
      getAll() {
        return cookieStore.getAll();
      },
      setAll(cookiesToSet) {
        try {
          cookiesToSet.forEach(({ name, value, options }) => cookieStore.set(name, value, options));
        } catch {
          // Server Components cannot write cookies. Proxy refreshes sessions before rendering.
        }
      },
    },
  });
}
