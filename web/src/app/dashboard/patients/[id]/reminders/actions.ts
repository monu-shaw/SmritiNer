"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { z } from "zod";
import { createServerSupabase } from "@/lib/supabase/server";

async function caregiverPatient(patientId: string) {
  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) redirect("/login");
  const { data: link, error } = await supabase.from("patient_caregivers")
    .select("patient_id")
    .eq("patient_id", patientId)
    .eq("caregiver_id", user.id)
    .maybeSingle();
  if (error) throw new Error("Patient access could not be verified.");
  if (!link) throw new Error("Patient not found.");
  return supabase;
}

const reminderIdSchema = z.object({ id: z.string().uuid(), patientId: z.string().uuid() });

export async function setReminderActive(id: string, patientId: string, active: boolean) {
  const parsed = reminderIdSchema.extend({ active: z.boolean() }).safeParse({ id, patientId, active });
  if (!parsed.success) throw new Error("Invalid reminder details.");
  const supabase = await caregiverPatient(parsed.data.patientId);
  const { data, error } = await supabase.from("reminders")
    .update({ is_active: parsed.data.active, updated_at: new Date().toISOString() })
    .eq("id", parsed.data.id)
    .eq("patient_id", parsed.data.patientId)
    .select("id")
    .maybeSingle();
  if (error) throw new Error("The reminder could not be updated.");
  if (!data) throw new Error("Reminder not found.");
  revalidateReminderPaths(parsed.data.patientId);
}

export async function deleteReminder(id: string, patientId: string) {
  const parsed = reminderIdSchema.safeParse({ id, patientId });
  if (!parsed.success) throw new Error("Invalid reminder details.");
  const supabase = await caregiverPatient(parsed.data.patientId);
  const { data, error } = await supabase.from("reminders")
    .delete()
    .eq("id", parsed.data.id)
    .eq("patient_id", parsed.data.patientId)
    .select("id")
    .maybeSingle();
  if (error) throw new Error("The reminder could not be deleted.");
  if (!data) throw new Error("Reminder not found.");
  revalidateReminderPaths(parsed.data.patientId);
}

function revalidateReminderPaths(patientId: string) {
  revalidatePath("/dashboard");
  revalidatePath(`/dashboard/patients/${patientId}/reminders`);
}
