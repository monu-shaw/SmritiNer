"use client";
export default function PatientOverviewError({ reset }: { reset: () => void }) {
  return <main className="dashboard-main patient-manager"><h1>Patient results could not be loaded</h1>
    <p>Please retry. If this followed an update, confirm that the game telemetry migration has been applied.</p>
    <button className="button" onClick={reset}>Try again</button></main>;
}
