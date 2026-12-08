"use client";

import Image from "next/image";
import { useActionState, useState } from "react";
import { deleteFamilyCard, saveFamilyCard } from "./actions";

type Card = { id: string; image_url: string; signedUrl: string | null; person_name: string; relationship: string; distractor_options: { mode?: string; options?: string[] } };

const suggestions = ["Mother", "Father", "Daughter", "Son", "Grandson", "Grandmother", "Neighbour", "Friend"];

export function FamilyCardForm({ patientId, card }: { patientId: string; card?: Card }) {
  const options = card?.distractor_options.options ?? ["", "", ""];
  const [state, action, busy] = useActionState(saveFamilyCard, { message: "" });
  const [mode, setMode] = useState(card?.distractor_options.mode ?? "WHO_IS_THIS");
  const [values, setValues] = useState(options);
  function autoFill() {
    const correct = mode === "WHO_IS_THIS" ? card?.person_name : card?.relationship;
    const pool = suggestions.filter((value) => value.toLowerCase() !== correct?.toLowerCase());
    setValues(pool.slice(0, 3));
  }
  return <form action={action} className="form-stack family-card-form">
    <input type="hidden" name="id" value={card?.id ?? ""} /><input type="hidden" name="patientId" value={patientId} />
    <label>Photo {card?.signedUrl && <Image src={card.signedUrl} alt={`Preview for ${card.person_name}`} width={120} height={120} unoptimized className="family-photo" />}<input name="photo" type="file" accept="image/jpeg,image/png,image/webp" required={!card} /></label>
    <label>Correct name<input name="personName" required maxLength={120} defaultValue={card?.person_name ?? ""} placeholder="For example, Anjali Devi" /></label>
    <label>Relationship<input name="relationship" required maxLength={80} defaultValue={card?.relationship ?? ""} placeholder="For example, Daughter" /></label>
    <label>Question mode<select name="mode" value={mode} onChange={(event) => setMode(event.target.value)}><option value="WHO_IS_THIS">Who is this? (name)</option><option value="WHAT_RELATIONSHIP">What is the relationship?</option></select></label>
    <fieldset><legend>Three wrong options</legend>{[0, 1, 2].map((index) => <label key={index}>Option {index + 1}<input name={`distractor${index + 1}`} required maxLength={120} value={values[index] ?? ""} onChange={(event) => setValues((current) => current.map((value, item) => item === index ? event.target.value : value))} /></label>)}<button type="button" className="button button-small" onClick={autoFill}>Auto-fill plausible distractors</button></fieldset>
    {state.message && <p role={state.ok ? "status" : "alert"} className={state.ok ? undefined : "form-error"}>{state.message}</p>}
    <button className="button button-primary" disabled={busy}>{busy ? "Saving…" : card ? "Save card changes" : "Save family card"}</button>
  </form>;
}

export function DeleteFamilyCardButton({ id, patientId }: { id: string; patientId: string }) {
  const [busy, setBusy] = useState(false);
  async function remove() { if (!window.confirm("Delete this family card?")) return; setBusy(true); await deleteFamilyCard(id, patientId); setBusy(false); }
  return <button className="button button-small" type="button" disabled={busy} onClick={remove}>{busy ? "Deleting…" : "Delete"}</button>;
}
