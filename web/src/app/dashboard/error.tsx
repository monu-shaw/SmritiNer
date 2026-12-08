"use client";
export default function DashboardError({ reset }: { reset: () => void }) {
  return <main className="dashboard-main"><h1>Dashboard could not be loaded</h1>
    <p>Please retry. If this followed an update, confirm that the game telemetry migration has been applied.</p>
    <button className="button" onClick={reset}>Try again</button></main>;
}
