"use client";

import Link from "next/link";

export default function PatientError({ error,reset }: { error: unknown; reset: () => void }) {
  return (
    <main className="dashboard-main patient-manager">
      <h1>Patient profiles could not be loaded</h1>
      <p>Try again. If the problem persists, confirm that both Supabase migrations were applied.</p>
      <p>{error instanceof Error ? error.message : "An unknown error occurred."}</p>
      <button className="button" onClick={reset}>Try again</button>
      <p><Link href="/dashboard">Back to dashboard</Link></p>
    </main>
  );
}
