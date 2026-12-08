"use client";
export default function FamilyError({ reset }: { reset: () => void }) { return <main className="dashboard-main patient-manager"><h1>Family cards could not be loaded</h1><button className="button" onClick={reset}>Try again</button></main>; }
