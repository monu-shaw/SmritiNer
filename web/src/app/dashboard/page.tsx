import Link from "next/link";
import { reminderCategoryLabel } from "./reminder-categories";
import { redirect } from "next/navigation";
import { getSupabaseConfig } from "@/lib/supabase/env";
import { createServerSupabase } from "@/lib/supabase/server";
import { ReminderForm } from "./reminder-form";
import { SignOutButton } from "./sign-out-button";
import { TrendChart, type TrendSeries } from "./trend-chart";
import { gameModes, gameModeName } from "@/lib/game-modes";
import { GameSummaries } from "./game-summaries";
import type { PatientScore } from "@/lib/patient-analytics";

type Patient = { id: string; full_name: string; preferred_language: string };
type Reminder = { id: string; title: string; voice_text: string; category: string; time_hhmm: string; locale: string; is_active: boolean; days_of_week: number[] };
type SyncEvent = { idempotency_key: string; event_type: string; payload: Record<string, unknown>; occurred_at: string };

const domains = [...gameModes, { name: "Memory (legacy / unspecified game)", color: "#68737b" }];

function getTrend(events: SyncEvent[]) {
  const indiaOffsetMs = 330 * 60 * 1000;
  const now = new Date(Date.now() + indiaOffsetMs);
  const thisMonday = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate()));
  thisMonday.setUTCDate(thisMonday.getUTCDate() - ((thisMonday.getUTCDay() + 6) % 7));
  const weeks = Array.from({ length: 6 }, (_, index) => {
    const start = new Date(thisMonday);
    start.setUTCDate(start.getUTCDate() - (5 - index) * 7);
    return { key: start.toISOString().slice(0, 10), label: start.toLocaleDateString("en-IN", { month: "short", day: "numeric", timeZone: "UTC" }) };
  });
  const sessions = events.filter((event) => event.event_type === "game_session.completed");
  const series: TrendSeries[] = domains.map((domain) => ({
    name: domain.name,
    color: domain.color,
    values: weeks.map((week) => {
      const scores = sessions.filter((event) => {
        const normalized = gameModeName(String(event.payload.domain), event.payload.game_mode as string | null | undefined);
        const eventDate = new Date(new Date(event.occurred_at).getTime() + indiaOffsetMs);
        const weekday = (eventDate.getUTCDay() + 6) % 7;
        eventDate.setUTCDate(eventDate.getUTCDate() - weekday);
        return normalized === domain.name && eventDate.toISOString().slice(0, 10) === week.key;
      });
      return scores.length ? Math.round(scores.reduce((sum, event) => sum + Number(event.payload.domain_score), 0) / scores.length) : null;
    }),
  }));
  return { labels: weeks.map((week) => week.label), series };
}

function getTrendFlags(series: TrendSeries[]) {
  return series.flatMap((item) => {
    const available = item.values.filter((value): value is number => value !== null);
    if (available.length < 2) return [];
    const recent = available.at(-1)!;
    const baselineValues = available.slice(-4, -1);
    if (!baselineValues.length) return [];
    const baseline = baselineValues.reduce((sum, value) => sum + value, 0) / baselineValues.length;
    return recent <= baseline * 0.85 ? [{ domain: item.name, recent, baseline: Math.round(baseline) }] : [];
  });
}

export default async function DashboardPage({ searchParams }: { searchParams: Promise<{ patient?: string }> }) {
  if (!getSupabaseConfig().configured) {
    return <ConfigurationScreen />;
  }

  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) redirect("/login");

  const { data: caregiverLinks, error: linksError } = await supabase
    .from("patient_caregivers")
    .select("patient_id")
    .eq("caregiver_id", user.id);
  const patientIds = (caregiverLinks ?? []).map((link) => link.patient_id);
  const { patient: requestedPatient } = await searchParams;

  let patients: Patient[] = [];
  let patientsError = false;
  if (patientIds.length) {
    const { data, error } = await supabase.from("patients").select("id, full_name, preferred_language").in("id", patientIds).order("full_name");
    patients = (data ?? []) as Patient[];
    patientsError = Boolean(error);
  }
  const patient = patients.find((candidate) => candidate.id === requestedPatient) ?? patients[0];

  let reminders: Reminder[] = [];
  let events: SyncEvent[] = [];
  let gameSessions: PatientScore[] = [];
  let dataError = Boolean(linksError || patientsError);
  if (patient) {
    const [remindersResult, eventsResult, sessionsResult] = await Promise.all([
      supabase.from("reminders").select("id, title, voice_text, category, time_hhmm, locale, is_active, days_of_week").eq("patient_id", patient.id).order("time_hhmm"),
      supabase.from("sync_events").select("idempotency_key, event_type, payload, occurred_at").eq("patient_id", patient.id).order("occurred_at", { ascending: false }).limit(600),
      supabase.from("game_sessions").select("id, idempotency_key, domain, game_mode, domain_score, difficulty_level, latency_ms, played_at").eq("patient_id", patient.id).order("played_at", { ascending: false }).order("id", { ascending: false }).limit(600),
    ]);
    reminders = (remindersResult.data ?? []) as Reminder[];
    gameSessions = sessionsResult.data ?? [];
    const games: SyncEvent[] = (sessionsResult.data ?? []).map((session) => ({
      idempotency_key: session.idempotency_key, event_type: "game_session.completed", payload: session, occurred_at: session.played_at,
    }));
    // Current patient sync writes game_sessions, not sync_events. Avoid duplicate legacy game entries.
    events = [...((eventsResult.data ?? []) as SyncEvent[]).filter((event) => event.event_type !== "game_session.completed"), ...games]
      .sort((a, b) => Date.parse(b.occurred_at) - Date.parse(a.occurred_at));
    dataError = dataError || Boolean(remindersResult.error || eventsResult.error || sessionsResult.error);
  }

  const trend = getTrend(events);
  const flags = getTrendFlags(trend.series);
  const activeReminders = reminders.filter((reminder) => reminder.is_active);
  const since = Date.now() - 7 * 24 * 60 * 60 * 1000;
  const recentSessions = events.filter((event) => event.event_type === "game_session.completed" && new Date(event.occurred_at).getTime() >= since).length;
  const recentReminderLogs = events.filter((event) => event.event_type === "reminder.completed" && new Date(event.occurred_at).getTime() >= since).length;
  const firstName = String(user.user_metadata?.full_name ?? user.email?.split("@")[0] ?? "Caregiver").split(" ")[0];

  return (
    <div className="dashboard-shell">
      <aside className="sidebar">
        <a className="brand-lockup" href="/dashboard"><span className="brand-mark">s</span><span>smriti <b>NER</b></span></a>
        <p className="sidebar-label">YOUR SPACE</p>
        <a className="side-link active" href="#overview"><span>◫</span> Overview</a>
        <a className="side-link" href="#trends"><span>⌁</span> Activity trends</a>
        <a className="side-link" href="#reminders"><span>◷</span> Daily reminders</a>
        <Link className="side-link" href="/dashboard/patients">Patient profiles</Link>
        <div className="sidebar-bottom">
          <div className="profile-chip"><div className="avatar">{firstName.slice(0, 1).toUpperCase()}</div><div><strong>{firstName}</strong><small>Caregiver</small></div></div>
          <div className="account-actions">
            <Link className="nav-account-link" href="/dashboard/reset-password">Reset password</Link>
            <SignOutButton />
          </div>
        </div>
      </aside>

      <main className="dashboard-main" id="overview">
        <header className="topbar">
          <div className="breadcrumb">Caregiver portal <span>/</span> Overview</div>
          <div className="cloud-pill"><i /> Private and synced</div>
        </header>

        <section className="welcome-row">
          <div>
            <p className="eyebrow">YOUR CARE OVERVIEW</p>
            <h1>Good to see you, {firstName}</h1>
            <p className="muted">A calm look at activity and everyday support.</p>
          </div>
          {patients.length > 1 && <form className="patient-picker" action="/dashboard" method="get">
            <label htmlFor="patient">Patient profile</label>
            <select id="patient" name="patient" defaultValue={patient?.id}>
              {patients.map((item) => <option key={item.id} value={item.id}>{item.full_name}</option>)}
            </select>
            <button className="button button-small" type="submit">View</button>
          </form>}
        </section>

        {dataError && <div className="notice-banner" role="status"><strong>Some records could not be loaded.</strong> Apply the Supabase migration and confirm this caregiver is linked to a patient.</div>}

        {!patient ? (
          <section className="empty-panel"><div className="empty-icon">♡</div><h2>No patient profile is linked yet</h2><p>Create a patient profile to start managing their care.</p><Link className="button button-primary" href="/dashboard/patients">Manage patients</Link></section>
        ) : <>
          <section className="patient-strip">
            <div className="patient-avatar">{patient.full_name.slice(0, 1).toUpperCase()}</div>
            <div className="patient-name"><span>Patient profile</span><strong>{patient.full_name}</strong></div>
            <div className="patient-language"><span>Preferred language</span><strong>{localeName(patient.preferred_language)}</strong></div>
            <span className="status-tag">On this care team</span>
          </section>

          <section className="stat-grid" aria-label="Recent activity summary">
            <article className="stat-card"><div className="stat-icon blue">✦</div><span>Game sessions · 7 days</span><strong>{recentSessions}</strong><small>Saved activity records</small></article>
            <article className="stat-card"><div className="stat-icon gold">◷</div><span>Reminders acknowledged · 7 days</span><strong>{recentReminderLogs}</strong><small>Logged on the tablet</small></article>
            <article className="stat-card"><div className="stat-icon green">✓</div><span>Active reminders</span><strong>{activeReminders.length}</strong><small>Scheduled daily support</small></article>
            <article className="stat-card"><div className="stat-icon violet">⌁</div><span>Trend flags</span><strong>{flags.length}</strong><small>For caregiver review</small></article>
          </section>

          <section className="content-card trend-section" id="trends">
            <div className="section-heading">
              <div><p className="eyebrow">LONGITUDINAL VIEW</p><h2>Activity by game</h2><p className="muted">Weekly average scores, separated by game. Overview uses up to 600 recent records; full history is on the patient overview.</p></div>
              <span className="period-tag">Last 6 weeks</span>
            </div>
            {events.some((event) => event.event_type === "game_session.completed") ? <TrendChart labels={trend.labels} series={trend.series} /> : (
              <div className="chart-empty"><div className="empty-icon">⌁</div><strong>Trend lines will appear after activities sync</strong><span>Game results are stored on the tablet first and sent when it can connect.</span></div>
            )}
            {flags.length > 0 && <div className="trend-alert"><span className="alert-mark">!</span><div><strong>Worth a closer look</strong><p>{flags.map((flag) => `${flag.domain}: recent activity is about 15% below its recent baseline`).join(" · ")}. Consider checking in with the patient and care team.</p></div></div>}
            <GameSummaries sessions={gameSessions} />
            <p className="chart-note">These activity summaries can vary from day to day. They are not a medical assessment or diagnosis.</p>
          </section>

          <section className="content-card reminder-section" id="reminders">
            <div className="section-heading"><div><p className="eyebrow">EVERYDAY SUPPORT</p><h2>Reminder schedule</h2><p className="muted">Changes will be available to the tablet on its next sync.</p></div><span className="count-tag">{activeReminders.length} active</span></div>
            {reminders.length > 0 ? <div className="reminder-list">
              {reminders.map((reminder) => <article className={`reminder-row ${reminder.is_active ? "" : "inactive"}`} key={reminder.id}>
                <div className="time-badge">{formatTime(reminder.time_hhmm)}</div>
                <div className="reminder-copy"><strong>{reminder.title}</strong><span>{reminderCategoryLabel(reminder.category)} · {localeName(reminder.locale)} · {formatDays(reminder.days_of_week)}</span>{reminder.voice_text && <small>{reminder.voice_text}</small>}</div>
                <details className="edit-details"><summary>Edit</summary><ReminderForm patientId={patient.id} reminder={reminder} /></details>
              </article>)}
            </div> : <p className="muted empty-inline">No reminders have been added.</p>}
            <details className="add-reminder"><summary><span>＋</span> Add a reminder</summary><ReminderForm patientId={patient.id} /></details>
          </section>

          <section className="content-card recent-section">
            <div className="section-heading"><div><p className="eyebrow">FROM THE TABLET</p><h2>Recent activity</h2></div></div>
            {events.length ? <ul className="activity-list">{events.slice(0, 6).map((event) => <li key={event.idempotency_key}>
              <span className={`activity-dot ${event.event_type === "game_session.completed" ? "dot-blue" : "dot-gold"}`} />
              <div><strong>{event.event_type === "game_session.completed" ? `${gameModeName(String(event.payload.domain), event.payload.game_mode as string | null | undefined)} activity completed` : "Reminder acknowledged"}</strong><span>{formatDate(event.occurred_at)}</span></div>
              {event.event_type === "game_session.completed" && <small>{Number(event.payload.domain_score)}% correct</small>}
            </li>)}</ul> : <p className="muted empty-inline">No activity has synced yet. Records stay on the tablet until a connection is available.</p>}
          </section>
        </>}
        <footer className="footer-note">Smriti NER · Caregiver support for everyday care <span>Data is private to linked care teams</span></footer>
      </main>
    </div>
  );
}

function localeName(locale: string) {
  return ({ as: "Assamese", mni: "Manipuri", kha: "Khasi", lus: "Mizo", bn: "Bengali", hi: "Hindi", en: "English" } as Record<string, string>)[locale] ?? locale;
}

function formatTime(time: string) {
  return new Date(`1970-01-01T${time}Z`).toLocaleTimeString("en-IN", { timeZone: "UTC", hour: "numeric", minute: "2-digit" });
}

function formatDays(values: number[]) {
  const labels = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];
  return values.length === 7 ? "Every day" : values.map((value) => labels[value - 1]).filter(Boolean).join(", ");
}

function formatDate(value: string) {
  return new Date(value).toLocaleString("en-IN", { dateStyle: "medium", timeStyle: "short", timeZone: "Asia/Kolkata" });
}

function ConfigurationScreen() {
  return <main className="setup-shell"><div className="setup-card"><a className="brand-lockup" href="/"><span className="brand-mark">s</span><span>smriti <b>NER</b></span></a><p className="eyebrow">CAREGIVER PORTAL</p><h1>Connect your Supabase project</h1><p className="muted">The dashboard and Android sync API are ready to use once the project environment is configured.</p><ol><li>Apply the SQL migration listed in the web README.</li><li>Copy <code>.env.example</code> to <code>.env.local</code>.</li><li>Set the public Supabase URL/key and the server-only secret, then restart the server.</li></ol><p className="setup-small">The Supabase secret is server-only and must never be exposed to the browser.</p></div></main>;
}
