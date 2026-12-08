import Image from "next/image";
import Link from "next/link";
import { notFound, redirect } from "next/navigation";
import { getSupabaseConfig } from "@/lib/supabase/env";
import { createServerSupabase } from "@/lib/supabase/server";
import { DeleteFamilyCardButton, FamilyCardForm } from "./family-controls";

type Card = { id: string; image_url: string; person_name: string; relationship: string; distractor_options: { mode?: string; options?: string[] } };

export default async function FamilyPage({ params }: { params: Promise<{ id: string }> }) {
  if (!getSupabaseConfig().configured) redirect("/dashboard");
  const { id } = await params;
  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) redirect("/login");
  const { data: patient } = await supabase.from("patients").select("id, full_name").eq("id", id).maybeSingle();
  if (!patient) notFound();
  const { data: cards, error } = await supabase.from("family_cards").select("id, image_url, person_name, relationship, distractor_options").eq("patient_id", id).order("created_at", { ascending: false });
  if (error) throw error;
  const withUrls = await Promise.all(((cards ?? []) as Card[]).map(async (card) => {
    const { data } = await supabase.storage.from("family-photos").createSignedUrl(card.image_url, 3600);
    return { ...card, signedUrl: data?.signedUrl ?? null };
  }));
  return <main className="dashboard-main patient-manager">
    <header className="topbar"><Link href={`/dashboard?patient=${id}`}>← {patient.full_name}</Link><Link href={`/dashboard/patients/${id}/games`}>Cognitive games →</Link></header>
    <section className="welcome-row"><div><p className="eyebrow">FAMILY MEMORY</p><h1>Identify family cards</h1><p className="muted">Build simple photo questions the tablet can use during practice.</p></div></section>
    <div className="patient-manager-grid"><section className="content-card"><h2>Add a family member</h2><FamilyCardForm patientId={id} /></section><section className="family-card-list">{withUrls.length === 0 ? <div className="content-card"><p>No family cards yet.</p></div> : withUrls.map((card) => <article className="content-card family-card" key={card.id}>{card.signedUrl ? <Image src={card.signedUrl} alt={`Photo of ${card.person_name}`} width={160} height={160} unoptimized className="family-photo" /> : <div className="family-photo-placeholder">Photo unavailable</div>}<div><h2>{card.person_name}</h2><p className="muted">{card.relationship} · {card.distractor_options.mode === "WHAT_RELATIONSHIP" ? "Relationship question" : "Name question"}</p><p className="muted">Wrong options: {(card.distractor_options.options ?? []).join(", ")}</p></div><details><summary>Edit</summary><FamilyCardForm patientId={id} card={card} /></details><DeleteFamilyCardButton id={card.id} patientId={id} /></article>)}</section></div>
  </main>;
}
