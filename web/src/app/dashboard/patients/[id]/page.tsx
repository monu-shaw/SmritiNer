import Link from "next/link";
import { notFound, redirect } from "next/navigation";
import { TrendChart, type TrendSeries } from "@/app/dashboard/trend-chart";
import { buildPatientAnalytics, type PatientScore } from "@/lib/patient-analytics";
import { getSupabaseConfig } from "@/lib/supabase/env";
import { createServerSupabase } from "@/lib/supabase/server";
import { gameModes } from "@/lib/game-modes";
import { GameSummaries } from "@/app/dashboard/game-summaries";

export default async function PatientOverviewPage({ params }: { params: Promise<{ id: string }> }) {
  if (!getSupabaseConfig().configured) redirect("/dashboard");
  const { id } = await params;
  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) redirect("/login");

  const { data: patient, error: patientError } = await supabase.from("patients")
    .select("id, full_name, preferred_language, baseline_score")
    .eq("id", id)
    .maybeSingle();
  if (patientError) throw patientError;
  if (!patient) notFound();

  const sessions: PatientScore[] = [];
  for (let offset = 0; ; offset += 1000) {
    const { data, error } = await supabase.from("game_sessions")
      .select("id, domain, game_mode, difficulty_level, latency_ms, domain_score, played_at")
      .eq("patient_id", id)
      .order("played_at", { ascending: true })
      .range(offset, offset + 999);
    if (error) throw error;
    sessions.push(...(data ?? []));
    if ((data?.length ?? 0) < 1000) break;
  }

  const analytics = buildPatientAnalytics(patient.baseline_score === null ? null : Number(patient.baseline_score), sessions);
  const recent = [...gameModes.map((game) => game.id), "LEGACY_MEMORY"].flatMap((mode) => analytics.games[mode].map((score) => ({ ...score, mode })))
    .sort((a, b) => Date.parse(a.played_at) - Date.parse(b.played_at))
    .slice(-18);
  const labels = recent.map((session) => new Date(session.played_at).toLocaleDateString("en-IN", { month: "short", day: "numeric", timeZone: "Asia/Kolkata" }));
  const series: TrendSeries[] = [...gameModes, { id: "LEGACY_MEMORY", name: "Memory (legacy / unspecified)", color: "#68737b" }].map((game) => ({
    name: game.name,
    color: game.color,
    values: recent.map((session) => session.mode === game.id ? session.domain_score : null),
  }));
  const languageName = ({ as: "Assamese", mni: "Manipuri", kha: "Khasi", lus: "Mizo", bn: "Bengali", hi: "Hindi", en: "English" } as Record<string, string>)[patient.preferred_language] ?? patient.preferred_language;

  return <main className="dashboard-main patient-manager">
    <header className="topbar"><Link href="/dashboard/patients">← Patient profiles</Link><Link href="/dashboard">Caregiver dashboard</Link></header>
    <section className="welcome-row">
      <div>
        <p className="eyebrow">PATIENT OVERVIEW</p>
        <h1>{patient.full_name}</h1>
        <p className="muted">Preferred language: {languageName}</p>
      </div>
    </section>
    <nav className="patient-overview-links" aria-label="Patient tools">
      <Link className="button button-small" href={`/dashboard/patients/${id}/reminders`}>Manage reminders</Link>
      <Link className="button button-small" href={`/dashboard/patients/${id}/games`}>Cognitive games</Link>
      <Link className="button button-small" href={`/dashboard/patients/${id}/family`}>Family cards</Link>
    </nav>
    <section className="content-card trend-section">
      <div className="section-heading">
        <div><p className="eyebrow">LONGITUDINAL VIEW</p><h2>Activity scores by game</h2><p className="muted">Each game is tracked separately. Older unspecified Memory results remain separate.</p></div>
        <span className="period-tag">{recent.length} recent sessions</span>
      </div>
      {recent.length ? <TrendChart labels={labels} series={series} /> : <div className="chart-empty"><strong>No game scores recorded yet</strong><span>Scores appear after activity syncs from the patient tablet.</span></div>}
      <GameSummaries sessions={sessions} />
      {analytics.decline_alert && <div className="trend-alert"><span className="alert-mark">!</span><div><strong>Recent scores are below baseline</strong><p>The latest three-session average is at least 15% below the recorded baseline. This is an activity summary, not a medical assessment.</p></div></div>}
      {analytics.baseline_score === null && <p className="chart-note">No baseline score has been recorded, so decline alerts are unavailable.</p>}
      <p className="chart-note">Scores can vary from session to session. This chart is not a medical assessment or diagnosis.</p>
    </section>
  </main>;
}
