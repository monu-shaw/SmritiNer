"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { z } from "zod";
import { createServerSupabase } from "@/lib/supabase/server";

const reminderFormSchema = z.object({
  id: z.string().uuid().optional().or(z.literal("")),
  patientId: z.string().uuid(),
  title: z.string().trim().min(1).max(120),
  details: z.string().trim().max(500),
  category: z.enum(["MEDICINE", "HYDRATION", "DAILY_ACTIVITY", "APPOINTMENT"]),
  localTime: z.string().regex(/^(?:[01]\d|2[0-3]):[0-5]\d$/),
  locale: z.enum(["as", "mni", "kha", "lus", "bn", "hi", "en"]),
  daysOfWeek: z.array(z.coerce.number().int().min(1).max(7)).min(1).max(7),
});

export type ReminderActionState = { message: string; ok: boolean };

export async function saveReminder(_state: ReminderActionState, formData: FormData): Promise<ReminderActionState> {
  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) redirect("/login");

  const parsed = reminderFormSchema.safeParse({
    id: String(formData.get("id") ?? ""),
    patientId: String(formData.get("patientId") ?? ""),
    title: String(formData.get("title") ?? ""),
    details: String(formData.get("details") ?? ""),
    category: String(formData.get("category") ?? ""),
    localTime: String(formData.get("localTime") ?? ""),
    locale: String(formData.get("locale") ?? ""),
    daysOfWeek: formData.getAll("daysOfWeek").map(String),
  });
  if (!parsed.success) return { message: "Please check the reminder details and try again.", ok: false };

  const { data: link, error: linkError } = await supabase
    .from("patient_caregivers")
    .select("patient_id")
    .eq("patient_id", parsed.data.patientId)
    .eq("caregiver_id", user.id)
    .maybeSingle();
  if (linkError) throw new Error("Patient access could not be verified.");
  if (!link) throw new Error("You do not have access to update this patient's reminders.");

  const { error } = await supabase.from("reminders").upsert({
    ...(parsed.data.id ? { id: parsed.data.id } : {}),
    patient_id: parsed.data.patientId,
    title: parsed.data.title,
    voice_text: parsed.data.details,
    category: parsed.data.category,
    time_hhmm: parsed.data.localTime,
    days_of_week: parsed.data.daysOfWeek,
    locale: parsed.data.locale,
    is_active: formData.get("active") === "on",
    updated_at: new Date().toISOString(),
  }, { onConflict: "id" });
  if (error) throw new Error("The reminder could not be saved. Please try again.");

  revalidatePath("/dashboard");
  revalidatePath(`/dashboard/patients/${parsed.data.patientId}/reminders`);
  return { message: parsed.data.id ? "Reminder updated." : "Reminder added.", ok: true };
}
