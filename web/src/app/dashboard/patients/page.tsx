import Link from "next/link";
import { redirect } from "next/navigation";
import { getSupabaseConfig } from "@/lib/supabase/env";
import { createServerSupabase } from "@/lib/supabase/server";
import { CopyPairingCode, DeletePatientForm, PatientForm } from "./patient-controls";
import { languages } from "./languages";
import { gameModeName } from "@/lib/game-modes";

export default async function PatientsPage() {
  if (!getSupabaseConfig().configured) redirect("/dashboard");
  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) redirect("/login");

  const { data: patients, error } = await supabase.from("patients")
    .select("id, full_name, age, preferred_language, pairing_code, caregiver_id")
    .order("full_name").order("id");

  if (error) throw error;

  const ids = (patients ?? []).map((patient) => patient.id);
  const { data: latest, error: activityError } = ids.length
    ? await supabase.from("latest_patient_activity")
      .select("patient_id, domain, game_mode, domain_score, played_at").in("patient_id", ids)
    : { data: [], error: null };
  const latestByPatient = new Map((latest ?? []).map((session) => [session.patient_id, session]));

  return (
    <main className="dashboard-main patient-manager">
      <header className="topbar"><Link href="/dashboard">← Dashboard</Link></header>
      <section className="welcome-row"><div><h1>Patient profiles</h1><p className="muted">Manage profiles and find the code for each tablet.</p></div></section>
      <div className="patient-manager-grid">
        <section className="content-card"><h2>Add a patient</h2><PatientForm /></section>
        <section aria-label="Your patients" className="patient-list">
          {activityError && <p role="status">Latest activity could not be loaded.</p>}
          {!patients?.length && <div className="content-card"><p>No patient profiles yet.</p></div>}
          {patients?.map((patient) => {
            const session = latestByPatient.get(patient.id);
            return (
              <article key={patient.id} className="content-card patient-profile">
                <h2><Link href={`/dashboard/patients/${patient.id}`}>{patient.full_name}</Link></h2>
                <p className="muted">{patient.age === null ? "Age not recorded" : `${patient.age} years old`} · {languages[patient.preferred_language as keyof typeof languages] ?? patient.preferred_language}</p>
                <CopyPairingCode code={patient.pairing_code} />
                <p>{session
                  ? `Latest activity: ${gameModeName(session.domain, session.game_mode)} · ${session.domain_score}% correct · ${new Date(session.played_at).toLocaleDateString("en-IN", { timeZone: "Asia/Kolkata" })}`
                  : activityError ? "Activity status unavailable" : "No game sessions recorded yet"}</p>
                <p className="patient-tools"><Link href={`/dashboard/patients/${patient.id}/reminders`}>Reminders</Link><Link href={`/dashboard/patients/${patient.id}/games`}>Cognitive games</Link><Link href={`/dashboard/patients/${patient.id}/family`}>Family cards</Link></p>
                {patient.caregiver_id === user.id && <>
                  <details><summary>Edit patient</summary>
                    <PatientForm key={`${patient.full_name}:${patient.age}:${patient.preferred_language}`} patient={patient} />
                  </details>
                  <DeletePatientForm id={patient.id} />
                </>}
              </article>
            );
          })}
        </section>
      </div>
    </main>
  );
}
