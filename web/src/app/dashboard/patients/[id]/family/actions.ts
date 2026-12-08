"use server";

import { randomUUID } from "node:crypto";
import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { z } from "zod";
import { createServerSupabase } from "@/lib/supabase/server";

const cardSchema = z.object({
  id: z.string().uuid().optional().or(z.literal("")),
  patientId: z.string().uuid(),
  personName: z.string().trim().min(1).max(120),
  relationship: z.string().trim().min(1).max(80),
  mode: z.enum(["WHO_IS_THIS", "WHAT_RELATIONSHIP"]),
  distractors: z.array(z.string().trim().min(1).max(120)).length(3),
});

async function caregiverPatient(patientId: string) {
  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) redirect("/login");
  const { data: link } = await supabase.from("patient_caregivers").select("patient_id").eq("patient_id", patientId).eq("caregiver_id", user.id).maybeSingle();
  if (!link) throw new Error("Patient not found.");
  return { supabase, user };
}

export type FamilyCardActionState = { message: string; ok?: boolean };

export async function saveFamilyCard(_state: FamilyCardActionState, formData: FormData): Promise<FamilyCardActionState> {
  try {
    const distractors = [0, 1, 2].map((index) => String(formData.get(`distractor${index + 1}`) ?? ""));
    const parsed = cardSchema.safeParse({ id: String(formData.get("id") ?? ""), patientId: formData.get("patientId"), personName: formData.get("personName"), relationship: formData.get("relationship"), mode: formData.get("mode"), distractors });
    if (!parsed.success || new Set(parsed.data.distractors.map((value) => value.toLowerCase())).size !== 3) return { message: "Enter three different distractor options." };
    const { supabase, user } = await caregiverPatient(parsed.data.patientId);
    const file = formData.get("photo");
    let imagePath: string | null = null;
    if (file instanceof File && file.size > 0) {
      if (file.size > 5 * 1024 * 1024 || !["image/jpeg", "image/png", "image/webp"].includes(file.type)) return { message: "Choose a JPEG, PNG, or WebP image up to 5 MB." };
      imagePath = `${user.id}/${parsed.data.patientId}/${randomUUID()}-${file.name.replace(/[^a-zA-Z0-9._-]/g, "_").slice(-80)}`;
      const { error } = await supabase.storage.from("family-photos").upload(imagePath, file, { contentType: file.type, upsert: false });
      if (error) return { message: "The family photo could not be uploaded." };
    }
    const row = { patient_id: parsed.data.patientId, image_url: imagePath, person_name: parsed.data.personName, relationship: parsed.data.relationship, distractor_options: { mode: parsed.data.mode, options: parsed.data.distractors } };
    if (parsed.data.id) {
      const { data: existing } = await supabase.from("family_cards").select("image_url").eq("id", parsed.data.id).eq("patient_id", parsed.data.patientId).maybeSingle();
      if (!existing) return { message: "This family card could not be found." };
      const { error } = await supabase.from("family_cards").update({ ...row, image_url: imagePath ?? existing.image_url }).eq("id", parsed.data.id).eq("patient_id", parsed.data.patientId);
      if (error) return { message: "The family card could not be updated." };
      if (imagePath && existing.image_url) await supabase.storage.from("family-photos").remove([existing.image_url]);
    } else {
      if (!imagePath) return { message: "Choose a family photo." };
      const { error } = await supabase.from("family_cards").insert({ ...row, image_url: imagePath });
      if (error) { await supabase.storage.from("family-photos").remove([imagePath]); return { message: "The family card could not be saved." }; }
    }
    revalidatePath(`/dashboard/patients/${parsed.data.patientId}/family`);
    return { message: parsed.data.id ? "Family card updated." : "Family card saved.", ok: true };
  } catch (error) {
    console.error("Family card save failed", error instanceof Error ? error.message : "unknown error");
    return { message: "The family card could not be saved." };
  }
}

export async function deleteFamilyCard(id: string, patientId: string) {
  const parsed = z.object({ id: z.string().uuid(), patientId: z.string().uuid() }).safeParse({ id, patientId });
  if (!parsed.success) return;
  const { supabase } = await caregiverPatient(parsed.data.patientId);
  const { data: card } = await supabase.from("family_cards").select("image_url").eq("id", parsed.data.id).eq("patient_id", parsed.data.patientId).maybeSingle();
  if (!card) return;
  await supabase.from("family_cards").delete().eq("id", parsed.data.id).eq("patient_id", parsed.data.patientId);
  await supabase.storage.from("family-photos").remove([card.image_url]);
  revalidatePath(`/dashboard/patients/${parsed.data.patientId}/family`);
}
