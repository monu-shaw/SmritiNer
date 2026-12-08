"use client";

import { useState, useTransition } from "react";
import { deleteReminder, setReminderActive } from "./actions";

export function ReminderControls({
  id,
  patientId,
  active,
}: {
  id: string;
  patientId: string;
  active: boolean;
}) {
  const [busy, startTransition] = useTransition();
  const [error, setError] = useState("");

  function toggle() {
    setError("");
    startTransition(async () => {
      try {
        await setReminderActive(id, patientId, !active);
      } catch {
        setError("The reminder could not be updated. Try again.");
      }
    });
  }

  function remove() {
    if (!window.confirm("Delete this reminder?")) return;
    setError("");
    startTransition(async () => {
      try {
        await deleteReminder(id, patientId);
      } catch {
        setError("The reminder could not be deleted. Try again.");
      }
    });
  }

  return <div className="reminder-actions">
    <button className="button button-small" type="button" disabled={busy} onClick={toggle}>
      {busy ? "Saving…" : active ? "Turn off" : "Turn on"}
    </button>
    <button className="button button-small button-danger" type="button" disabled={busy} onClick={remove}>
      Delete
    </button>
    {error && <span className="form-error" role="alert">{error}</span>}
  </div>;
}
