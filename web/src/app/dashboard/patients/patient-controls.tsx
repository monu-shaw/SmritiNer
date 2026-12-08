"use client";

import { useActionState, useState } from "react";
import { deletePatient, savePatient } from "./actions";

import { languages } from "./languages";

type PatientDraft = { id: string; full_name: string; age: number | null; preferred_language: string };

export function PatientForm({ patient }: { patient?: PatientDraft }) {
  const [state, action, busy] = useActionState(savePatient.bind(null, patient?.id ?? null), { message: "" });
  return (
    <form action={action} className="form-stack">
      <label>Full name<input name="fullName" required maxLength={120} defaultValue={patient?.full_name} /></label>
      <label>Age<input name="age" type="number" required min={0} max={130} step={1} defaultValue={patient?.age ?? undefined} /></label>
      <label>Preferred language
        <select name="language" defaultValue={patient?.preferred_language ?? "as"}>
          {Object.entries(languages).map(([code, label]) => <option key={code} value={code}>{label}</option>)}
        </select>
      </label>
      {state.message && <p className={state.ok ? undefined : "form-error"} role={state.ok ? "status" : "alert"}>{state.message}</p>}
      <button className="button button-primary" disabled={busy}>
        {busy ? "Saving…" : patient ? "Save changes" : "Create patient"}
      </button>
    </form>
  );
}

export function CopyPairingCode({ code }: { code: string }) {
  const [status, setStatus] = useState("");
  async function copy() {
    try {
      await navigator.clipboard.writeText(code);
      setStatus("Copied.");
    } catch {
      setStatus("Select the displayed code to copy it manually.");
    }
  }

  return (
    <div className="pairing-code">
      <span>Pairing code <code>{code}</code></span>
      <button type="button" className="button button-small" onClick={copy}>Copy Code</button>
      <span role="status">{status}</span>
    </div>
  );
}

export function DeletePatientForm({ id }: { id: string }) {
  const [state, action, busy] = useActionState(deletePatient.bind(null, id), { message: "" });
  return (
    <details>
      <summary>Delete patient</summary>
      <form action={action} className="form-stack">
        <p>This permanently deletes the patient profile, its activity history, reminders, and linked devices.</p>
        <label className="toggle-row"><input name="confirm" type="checkbox" required /> I want to delete this patient profile.</label>
        {state.message && <p role="alert" className="form-error">{state.message}</p>}
        <button className="button" disabled={busy}>{busy ? "Deleting…" : "Permanently delete patient"}</button>
      </form>
    </details>
  );
}
