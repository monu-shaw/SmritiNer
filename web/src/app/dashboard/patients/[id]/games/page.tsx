import Link from "next/link";
import { notFound, redirect } from "next/navigation";
import { getSupabaseConfig } from "@/lib/supabase/env";
import { createServerSupabase } from "@/lib/supabase/server";
import { GameControls } from "./game-controls";

export default async function GamesPage({ params }: { params: Promise<{ id: string }> }) {
  if (!getSupabaseConfig().configured) redirect("/dashboard");
  const { id } = await params;
  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) redirect("/login");
  const { data: patient } = await supabase.from("patients").select("id, full_name").eq("id", id).maybeSingle();
  if (!patient) notFound();
  const { data: configs, error } = await supabase.from("game_configs").select("id, domain, difficulty_level, ai_generated_payload, updated_at").eq("patient_id", id).in("domain", ["MEMORY", "ATTENTION", "ROUTINE", "PATTERN"]).order("updated_at", { ascending: false });
  if (error) throw error;
  return <main className="dashboard-main patient-manager">
    <header className="topbar"><Link href={`/dashboard?patient=${id}`}>← {patient.full_name}</Link><Link href={`/dashboard/patients/${id}/family`}>Family memory cards →</Link></header>
    <section className="welcome-row"><div><p className="eyebrow">CAREGIVER TOOLS</p><h1>Cognitive game rounds</h1><p className="muted">Create gentle, culturally familiar rounds for the tablet.</p></div></section>
    <div className="patient-manager-grid"><section className="content-card"><h2>Generate a round</h2><GameControls patientId={id} configs={configs ?? []} /></section><section><div className="content-card"><h2>Saved rounds</h2><p className="muted">Regenerating a domain replaces its previous saved round.</p></div></section></div>
  </main>;
}
