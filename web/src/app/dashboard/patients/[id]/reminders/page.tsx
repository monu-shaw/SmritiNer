import Link from "next/link";
import { notFound, redirect } from "next/navigation";
import { reminderCategoryLabel } from "@/app/dashboard/reminder-categories";
import { ReminderForm } from "@/app/dashboard/reminder-form";
import { getSupabaseConfig } from "@/lib/supabase/env";
import { createServerSupabase } from "@/lib/supabase/server";
import { ReminderControls } from "./reminder-controls";

type Reminder = {
  id: string;
  title: string;
  voice_text: string;
  category: string;
  time_hhmm: string;
  locale: string;
  is_active: boolean;
  days_of_week: number[];
};

const dayLabels = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];
const locales: Record<string, string> = { as: "Assamese", mni: "Manipuri", kha: "Khasi", lus: "Mizo", bn: "Bengali", hi: "Hindi", en: "English" };

export default async function RemindersPage({ params }: { params: Promise<{ id: string }> }) {
  if (!getSupabaseConfig().configured) redirect("/dashboard");
  const { id } = await params;
  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) redirect("/login");

  const { data: patient, error: patientError } = await supabase.from("patients")
    .select("id, full_name")
    .eq("id", id)
    .maybeSingle();
  if (patientError) throw patientError;
  if (!patient) notFound();

  const { data, error } = await supabase.from("reminders")
    .select("id, title, voice_text, category, time_hhmm, locale, is_active, days_of_week")
    .eq("patient_id", id)
    .order("time_hhmm")
    .order("title");
  if (error) throw error;
  const reminders = (data ?? []) as Reminder[];

  return <main className="dashboard-main patient-manager">
    <header className="topbar">
      <Link href={`/dashboard/patients/${id}`}>← {patient.full_name}</Link>
      <Link href="/dashboard/patients">Patient profiles</Link>
    </header>
    <section className="welcome-row">
      <div>
        <p className="eyebrow">EVERYDAY SUPPORT</p>
        <h1>Reminder manager</h1>
        <p className="muted">Set a clear time, repeating days, and the words your patient will hear.</p>
      </div>
    </section>
    <div className="patient-manager-grid reminder-manager-grid">
      <section className="content-card">
        <h2>Add a reminder</h2>
        <ReminderForm patientId={id} />
      </section>
      <section className="reminder-manager-list" aria-label="Patient reminders">
        {!reminders.length && <div className="content-card"><p>No reminders yet. Add one to make it available to the tablet on its next sync.</p></div>}
        {reminders.map((reminder) => (
          <article className={`content-card managed-reminder ${reminder.is_active ? "" : "inactive"}`} key={reminder.id}>
            <div className="section-heading">
              <div>
                <p className="eyebrow">{reminderCategoryLabel(reminder.category)} · {reminder.is_active ? "ACTIVE" : "INACTIVE"}</p>
                <h2>{reminder.title}</h2>
                <p className="muted">{reminder.time_hhmm.slice(0, 5)} · {formatDays(reminder.days_of_week)} · {locales[reminder.locale] ?? reminder.locale}</p>
              </div>
              <ReminderControls id={reminder.id} patientId={id} active={reminder.is_active} />
            </div>
            {reminder.voice_text && <p className="reminder-spoken-text">“{reminder.voice_text}”</p>}
            <details>
              <summary>Edit reminder</summary>
              <ReminderForm patientId={id} reminder={reminder} />
            </details>
          </article>
        ))}
      </section>
    </div>
  </main>;
}

function formatDays(days: number[]) {
  return days.length === 7 ? "Every day" : days.map((day) => dayLabels[day - 1]).filter(Boolean).join(", ");
}
