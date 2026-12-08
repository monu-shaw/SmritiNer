"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { z } from "zod";
import { createServerSupabase } from "@/lib/supabase/server";

export async function deleteGameConfig(id: string, patientId: string) {
  const configId = z.string().uuid().safeParse(id);
  const patient = z.string().uuid().safeParse(patientId);
  if (!configId.success || !patient.success) return;
  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) redirect("/login");
  const { data: link } = await supabase.from("patient_caregivers").select("patient_id").eq("patient_id", patient.data).eq("caregiver_id", user.id).maybeSingle();
  if (!link) return;
  await supabase.from("game_configs").delete().eq("id", configId.data).eq("patient_id", patient.data);
  revalidatePath(`/dashboard/patients/${patient.data}/games`);
}
