"use client";

import { useState } from "react";
import { deleteGameConfig } from "./actions";

type Config = { id: string; domain: string; difficulty_level: number; ai_generated_payload: Record<string, unknown>; updated_at: string };
const domains = ["MEMORY", "ATTENTION", "ROUTINE", "PATTERN"] as const;
const contexts = ["Assam", "Manipur", "Meghalaya", "Mizoram"] as const;

export function GameControls({ patientId, configs }: { patientId: string; configs: Config[] }) {
  const [domain, setDomain] = useState<(typeof domains)[number]>("MEMORY");
  const [difficulty, setDifficulty] = useState("easy");
  const [context, setContext] = useState<(typeof contexts)[number]>("Assam");
  const [autoAdjust, setAutoAdjust] = useState(false);
  const [busy, setBusy] = useState(false);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [message, setMessage] = useState("");
  const [items, setItems] = useState(configs);

  async function generate(event: React.FormEvent) {
    event.preventDefault(); setBusy(true); setMessage("");
    try {
      const response = await fetch("/api/games/generate", { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ patientId, domain, difficulty, autoAdjust, culturalContext: context }) });
      const result = await response.json() as { config?: Config; error?: string };
      if (!response.ok || !result.config) throw new Error(result.error ?? "Could not generate a round.");
      setItems((current) => [result.config!, ...current.filter((item) => item.domain !== result.config!.domain)]);
      setMessage("Round saved.");
    } catch (error) { setMessage(error instanceof Error ? error.message : "Could not generate a round."); }
    finally { setBusy(false); }
  }

  async function remove(config: Config) {
    if (!window.confirm("Delete this saved round?")) return;
    setDeletingId(config.id);
    try {
      await deleteGameConfig(config.id, patientId);
      setItems((current) => current.filter((item) => item.id !== config.id));
    } finally {
      setDeletingId(null);
    }
  }

  return <>
    <form className="form-stack game-generator" onSubmit={generate}>
      <label>Domain<select value={domain} onChange={(event) => setDomain(event.target.value as typeof domain)}>{domains.map((value) => <option key={value}>{value}</option>)}</select></label>
      <label>Target difficulty<select value={difficulty} onChange={(event) => setDifficulty(event.target.value)} disabled={autoAdjust}><option value="easy">Easy</option><option value="medium">Medium</option><option value="hard">Hard</option></select></label>
      <label>Cultural context<select value={context} onChange={(event) => setContext(event.target.value as typeof context)}>{contexts.map((value) => <option key={value}>{value}</option>)}</select></label>
      <label className="toggle-row"><input type="checkbox" checked={autoAdjust} onChange={(event) => setAutoAdjust(event.target.checked)} /> Let the adaptive engine choose</label>
      {message && <p role="status" className={message === "Round saved." ? undefined : "form-error"}>{message}</p>}
      <button className="button button-primary" disabled={busy}>{busy ? "Generating…" : "Generate round"}</button>
    </form>
    <div className="game-config-list">
      {items.length === 0 ? <p className="muted">No saved rounds yet.</p> : items.map((config) => {
        const payload = config.ai_generated_payload;
        const rounds = Array.isArray(payload.rounds) ? payload.rounds : [];
        return <article className="game-config-card" key={config.id}>
          <div className="section-heading"><div><p className="eyebrow">{config.domain} · LEVEL {config.difficulty_level}</p><h3>{String(payload.title ?? "Cognitive round")}</h3></div><button className="button button-small" type="button" disabled={deletingId === config.id} onClick={() => remove(config)}>{deletingId === config.id ? "Deleting…" : "Delete"}</button></div>
          <p>{String(payload.instructions ?? "A caregiver-created cognitive activity.")}</p>
          <p className="muted">{rounds.length} rounds · {String(payload.culturalContext ?? "Local context")} · Updated {new Date(config.updated_at).toLocaleDateString("en-IN")}</p>
          <details><summary>Preview items</summary><ol>{rounds.slice(0, 5).map((round, index) => <li key={index}>{typeof round === "object" && round !== null ? JSON.stringify(round) : String(round)}</li>)}</ol></details>
        </article>;
      })}
    </div>
  </>;
}
