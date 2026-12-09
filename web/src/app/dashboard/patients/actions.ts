"use server";

import { randomInt } from "node:crypto";
import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { z } from "zod";
import { createServerSupabase } from "@/lib/supabase/server";

const patientSchema = z.object({
  full_name: z.string().trim().min(1).max(120),
  age: z.string().regex(/^\d{1,3}$/).transform(Number).pipe(z.number().int().min(0).max(130)),
  preferred_language: z.enum(["as", "mni", "kha", "lus", "bn", "hi", "en"]),
});
const patientId = z.string().uuid();
const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

export type PatientActionState = { message: string; ok?: boolean };

async function caregiverSession() {
  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) redirect("/login");
  return { supabase, user };
}

function refreshPatients(message: string): PatientActionState {
  revalidatePath("/dashboard");
  revalidatePath("/dashboard/patients");
  return { message, ok: true };
}

export async function savePatient(id: string | null, _state: PatientActionState, formData: FormData): Promise<PatientActionState> {
  const { supabase, user } = await caregiverSession();
  const patient = patientSchema.safeParse({
    full_name: formData.get("fullName"),
    age: formData.get("age"),
    preferred_language: formData.get("language"),
  });
  if (!patient.success) return { message: "Enter a name, an age from 0 to 130, and a supported language." };

  if (id !== null) {
    if (!patientId.safeParse(id).success) return { message: "Invalid patient profile." };
    const { data, error } = await supabase.from("patients").update(patient.data)
      .eq("id", id).eq("caregiver_id", user.id).select("id").maybeSingle();
    if (error || !data) return { message: "This patient profile could not be updated." };
    return refreshPatients("Patient profile updated.");
  }

  const metadata = user.user_metadata;
  const fullName = typeof metadata.full_name === "string" ? metadata.full_name.trim().slice(0, 120) : "";
  const phone = typeof metadata.phone === "string" ? metadata.phone.trim().slice(0, 32) : null;
  const { error: profileError } = await supabase.from("caregivers").upsert({
    id: user.id,
    full_name: fullName || "Caregiver",
    phone: phone || null,
  }, { onConflict: "id", ignoreDuplicates: true });
  if (profileError) return { message: "Your caregiver profile could not be loaded. Check the database setup and try again." };

  for (let attempt = 0; attempt < 8; attempt += 1) {
    const pairingCode = Array.from({ length: 6 }, () => alphabet[randomInt(alphabet.length)]).join("");
    const { error } = await supabase.from("patients").insert({
      ...patient.data,
      caregiver_id: user.id,
      pairing_code: pairingCode,
    });
    if (!error) return refreshPatients(`Patient profile created. Pairing code: ${pairingCode}.`);
    if (error.code !== "23505" || !error.message.includes("patients_pairing_code_key")) break;
  }

  return { message: "The patient profile could not be created. Try again." };
}

export async function deletePatient(id: string, _state: PatientActionState, formData: FormData): Promise<PatientActionState> {
  const { supabase, user } = await caregiverSession();
  if (!patientId.safeParse(id).success) return { message: "Invalid patient profile." };
  if (formData.get("confirm") !== "on") return { message: "Confirm that you want to delete this patient." };
  const { data, error } = await supabase.from("patients").delete()
    .eq("id", id).eq("caregiver_id", user.id).select("id").maybeSingle();
  if (error || !data) return { message: "This patient profile could not be deleted." };
  return refreshPatients("Patient profile deleted.");
}
