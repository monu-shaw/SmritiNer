import { gameModes } from "@/lib/game-modes";
import { buildPatientAnalytics, type PatientScore } from "@/lib/patient-analytics";

export function GameSummaries({ sessions }: { sessions: PatientScore[] }) {
  const analytics = buildPatientAnalytics(null, sessions);
  return <section aria-label="Results for all eight games">
    <h3>Results by game</h3>
    <div className="patient-manager-grid">{gameModes.map((game) => {
      const rows = analytics.games[game.id];
      const latest = rows.at(-1);
      const timed = rows.filter((row) => row.latency_ms != null);
      const averageLatency = timed.length ? Math.round(timed.reduce((sum, row) => sum + Number(row.latency_ms), 0) / timed.length) : null;
      return <article className="content-card" key={game.id}>
        <h4>{game.name}</h4>
        {latest ? <>
          <p>{rows.length} scored responses / records · Latest score: {latest.domain_score}%</p>
          <p>Latest played level: {latest.difficulty_level ?? "Not recorded"}</p>
          <p>Average response time: {averageLatency === null ? "Not recorded" : `${(averageLatency / 1000).toFixed(1)} seconds`}</p>
        </> : <p>No results synced for this game yet.</p>}
      </article>;
    })}</div>
    {!!analytics.games.LEGACY_MEMORY.length && <p className="chart-note">{analytics.games.LEGACY_MEMORY.length} older Memory records have no game identifier. They are not assigned to a specific game.</p>}
    <p className="chart-note">Levels describe the last played response, not a live tablet setting. Older records may lack response times. Individual answers may be saved as separate records.</p>
  </section>;
}
