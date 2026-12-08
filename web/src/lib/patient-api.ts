import { createHash } from "node:crypto";
import { NextResponse } from "next/server";
import type { NextRequest } from "next/server";
import { createAdminSupabase } from "@/lib/supabase/admin";
import { pairingCodeSchema } from "@/lib/patient-api-contract";

export { pairingCodeSchema } from "@/lib/patient-api-contract";

export function problem(status: number, title: string, detail: string, instance: string, extraHeaders: Record<string, string> = {}) {
  const type = `urn:smriti-ner:problems:${title.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/(^-|-$)/g, "")}`;
  return NextResponse.json(
    { type, title, status, detail, instance },
    { status, headers: { "Content-Type": "application/problem+json", "Cache-Control": "no-store", ...extraHeaders } },
  );
}

export async function findPatientByCode(code: string) {
  const supabase = createAdminSupabase();
  const { data: patient, error } = await supabase
    .from("patients")
    .select("id, full_name, preferred_language, pairing_code, baseline_score")
    .eq("pairing_code", code)
    .maybeSingle();

  if (error) throw error;
  return { supabase, patient };
}

export function serverUnavailable(instance: string) {
  return problem(503, "Service Unavailable", "The patient sync service is not configured.", instance);
}

export async function readBoundedJson(request: NextRequest, maxBytes: number) {
  const contentLength = Number(request.headers.get("content-length") ?? 0);
  if (contentLength > maxBytes) return { error: "too_large" as const };
  const reader = request.body?.getReader();
  if (!reader) return { error: "invalid" as const };

  const chunks: Uint8Array[] = [];
  let byteCount = 0;
  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      byteCount += value.byteLength;
      if (byteCount > maxBytes) {
        await reader.cancel();
        return { error: "too_large" as const };
      }
      chunks.push(value);
    }
    const raw = Buffer.concat(chunks.map((chunk) => Buffer.from(chunk))).toString("utf8");
    return { body: JSON.parse(raw) as unknown };
  } catch {
    return { error: "invalid" as const };
  }
}

const developmentWindows = new Map<string, { count: number; expiresAt: number }>();
let developmentRequests = 0;

export async function enforcePairingRateLimit(request: NextRequest, scope: string, limit: number) {
  const instance = request.nextUrl.pathname;
  const ip = request.headers.get("x-forwarded-for")?.split(",")[0]?.trim()
    || request.headers.get("x-real-ip")
    || "unknown";
  const key = `smriti:patient-api:${createHash("sha256").update(`${scope}:${ip}`).digest("hex")}`;
  const redisUrl = process.env.UPSTASH_REDIS_REST_URL;
  const redisToken = process.env.UPSTASH_REDIS_REST_TOKEN;

  if (!redisUrl || !redisToken) {
    if (process.env.NODE_ENV === "production") {
      return problem(503, "Service Unavailable", "Pairing rate limiting is not configured.", instance);
    }
    const now = Date.now();
    const current = developmentWindows.get(key);
    const window = current && current.expiresAt > now ? current : { count: 0, expiresAt: now + 60_000 };
    window.count += 1;
    developmentWindows.set(key, window);
    developmentRequests += 1;
    if (developmentRequests % 100 === 0) {
      for (const [windowKey, value] of developmentWindows) {
        if (value.expiresAt <= now) developmentWindows.delete(windowKey);
      }
    }
    return window.count > limit
      ? problem(429, "Too Many Requests", "Wait one minute before retrying.", instance, { "Retry-After": "60" })
      : null;
  }

  try {
    const baseUrl = redisUrl.replace(/\/+$/, "");
    const encodedKey = encodeURIComponent(key);
    const increment = await fetch(`${baseUrl}/incr/${encodedKey}`, {
      headers: { Authorization: `Bearer ${redisToken}` },
      cache: "no-store",
    });
    if (!increment.ok) throw new Error("Rate limit counter unavailable.");
    const result = await increment.json() as { result?: unknown };
    if (typeof result.result !== "number") throw new Error("Rate limit counter returned an invalid result.");
    if (result.result === 1) {
      const expiry = await fetch(`${baseUrl}/expire/${encodedKey}/60`, {
        headers: { Authorization: `Bearer ${redisToken}` },
        cache: "no-store",
      });
      if (!expiry.ok) throw new Error("Rate limit expiry could not be set.");
    }
    return result.result > limit
      ? problem(429, "Too Many Requests", "Wait one minute before retrying.", instance, { "Retry-After": "60" })
      : null;
  } catch (error) {
    console.error("Patient API rate limiter failed", error instanceof Error ? error.message : "unknown error");
    return problem(503, "Service Unavailable", "Pairing rate limiting is temporarily unavailable.", instance);
  }
}
