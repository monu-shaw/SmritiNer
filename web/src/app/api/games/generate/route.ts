import { NextResponse } from "next/server";
import { z } from "zod";
import { createServerSupabase } from "@/lib/supabase/server";

const requestSchema = z.object({
  patientId: z.string().uuid(),
  domain: z.enum(["MEMORY", "ATTENTION", "ROUTINE", "PATTERN"]),
  difficulty: z.enum(["easy", "medium", "hard"]),
  autoAdjust: z.boolean().default(false),
  culturalContext: z.enum(["Assam", "Manipur", "Meghalaya", "Mizoram"]),
});

const payloadSchema = z.object({
  title: z.string().trim().min(1).max(140),
  instructions: z.string().trim().min(1).max(500),
  locale: z.string().trim().min(2).max(12),
  culturalContext: z.string().trim().min(1).max(40),
  rounds: z.array(z.record(z.string(), z.unknown())).min(1).max(10),
});

type GenerateRequest = z.infer<typeof requestSchema>;

const difficultyLevel: Record<GenerateRequest["difficulty"], number> = { easy: 1, medium: 2, hard: 3 };

const localized: Record<GenerateRequest["culturalContext"], { locale: string; places: string[]; names: string[] }> = {
  Assam: { locale: "as", places: ["Guwahati", "Majuli", "Sivasagar"], names: ["Anjali", "Ranjit", "Madhuri"] },
  Manipur: { locale: "mni", places: ["Imphal", "Loktak", "Ukhrul"], names: ["Ibemcha", "Ningthou", "Thoibi"] },
  Meghalaya: { locale: "kha", places: ["Shillong", "Cherrapunji", "Jowai"], names: ["Meban", "Kynpham", "Iamon"] },
  Mizoram: { locale: "lus", places: ["Aizawl", "Lunglei", "Champhai"], names: ["Lalruati", "Malsawma", "Vanlalhri"] },
};

function fallback(request: GenerateRequest, level: number) {
  const context = localized[request.culturalContext];
  const count = level === 1 ? 3 : level === 2 ? 4 : 5;
  const common = { locale: context.locale, culturalContext: request.culturalContext };
  if (request.domain === "MEMORY") return { ...common, title: `Remember familiar names from ${request.culturalContext}`, instructions: "Look carefully, then choose the item you saw earlier.", rounds: context.names.slice(0, count).map((name, index) => ({ id: index + 1, prompt: `Remember ${name}`, answer: name, options: [name, context.names[(index + 1) % context.names.length], context.places[index % context.places.length]] })) };
  if (request.domain === "ATTENTION") return { ...common, title: `Notice places in ${request.culturalContext}`, instructions: "Find the place that matches the target clue.", rounds: context.places.slice(0, count).map((place, index) => ({ id: index + 1, target: place, options: [place, context.places[(index + 1) % context.places.length], context.names[index % context.names.length]] })) };
  if (request.domain === "ROUTINE") return { ...common, title: `A gentle daily routine in ${request.culturalContext}`, instructions: "Put each familiar activity in a sensible order.", rounds: Array.from({ length: count }, (_, index) => ({ id: index + 1, sequence: ["Wake up", "Have tea", `Visit ${context.places[index % context.places.length]}`, "Rest"].slice(0, level + 2) })) };
  return { ...common, title: `Complete a simple pattern from ${request.culturalContext}`, instructions: "Choose the item that comes next in the pattern.", rounds: Array.from({ length: count }, (_, index) => ({ id: index + 1, grid: [index + 1, index + 2, index + 3, index + 4], answer: index + 5 })) };
}

function extractJson(text: string) {
  const fenced = text.match(/```(?:json)?\s*([\s\S]*?)\s*```/i)?.[1];
  const candidate = fenced ?? text.match(/\{[\s\S]*\}/)?.[0];
  if (!candidate) throw new Error("Gemini did not return JSON");
  return JSON.parse(candidate) as unknown;
}

async function generateWithGemini(request: GenerateRequest, level: number, patientName: string) {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) return null;
  const context = localized[request.culturalContext];
  const prompt = [
    "Generate one safe, respectful cognitive game configuration for an older adult.",
    "Return JSON only with keys: title, instructions, locale, culturalContext, rounds.",
    "rounds must be an array of 3 to 8 small JSON objects and must not contain medical claims, private data, or unsafe instructions.",
    `Patient display name: ${patientName}. Domain: ${request.domain}. Difficulty: ${level}/3. Cultural context: ${request.culturalContext}. Use culturally familiar examples such as ${context.places.join(", ")} and names such as ${context.names.join(", ")}. Prefer locale ${context.locale}.`,
  ].join("\n");
  const response = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${encodeURIComponent(apiKey)}`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ contents: [{ parts: [{ text: prompt }] }], generationConfig: { temperature: 0.35, responseMimeType: "application/json" } }),
    cache: "no-store",
  });
  if (!response.ok) throw new Error(`Gemini request failed with ${response.status}`);
  const result = await response.json() as { candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }> };
  const text = result.candidates?.[0]?.content?.parts?.map((part) => part.text ?? "").join("") ?? "";
  return payloadSchema.parse(extractJson(text));
}

async function caregiverPatient(patientId: string) {
  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) return { supabase, user: null, patient: null };
  const { data: link } = await supabase.from("patient_caregivers").select("patient_id").eq("patient_id", patientId).eq("caregiver_id", user.id).maybeSingle();
  if (!link) return { supabase, user, patient: null };
  const { data: patient } = await supabase.from("patients").select("id, full_name").eq("id", patientId).maybeSingle();
  return { supabase, user, patient };
}

export async function POST(request: globalThis.Request) {
  try {
    const input = requestSchema.parse(await request.json());
    const { supabase, user, patient } = await caregiverPatient(input.patientId);
    if (!user) return NextResponse.json({ error: "Sign in required." }, { status: 401 });
    if (!patient) return NextResponse.json({ error: "Patient not found." }, { status: 404 });
    let level = difficultyLevel[input.difficulty];
    if (input.autoAdjust) {
      const { data } = await supabase.from("adaptive_parameters").select("difficulty_level").eq("patient_id", input.patientId).eq("domain", input.domain).maybeSingle();
      level = Math.min(3, Math.max(1, data?.difficulty_level ?? 1));
    }
    let payload: z.infer<typeof payloadSchema> = fallback(input, level);
    let source: "gemini" | "fallback" = "fallback";
    try {
      const generated = await generateWithGemini(input, level, patient.full_name);
      if (generated) { payload = generated; source = "gemini"; }
    } catch (error) {
      console.error("Game generation provider failed; using fallback", error instanceof Error ? error.message : "unknown error");
    }
    const { data, error } = await supabase.from("game_configs").upsert({ patient_id: input.patientId, domain: input.domain, difficulty_level: level, ai_generated_payload: { ...payload, generatedBy: source, generatedAt: new Date().toISOString() }, updated_at: new Date().toISOString() }, { onConflict: "patient_id,domain" }).select("id, domain, difficulty_level, ai_generated_payload, updated_at").single();
    if (error) return NextResponse.json({ error: "The game round could not be saved." }, { status: 500 });
    return NextResponse.json({ config: data }, { status: 201 });
  } catch (error) {
    if (error instanceof z.ZodError) return NextResponse.json({ error: "Check the game settings and try again." }, { status: 400 });
    console.error("Game generation failed", error instanceof Error ? error.message : "unknown error");
    return NextResponse.json({ error: "The game round could not be generated." }, { status: 500 });
  }
}
