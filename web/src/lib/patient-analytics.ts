import { gameModes, resolveGameMode } from "./game-modes";
export const analyticsDomains = ["MEMORY", "ATTENTION", "ROUTINE", "PATTERN", "FAMILY_FACE"] as const;

export type PatientScore = {
  id?: string;
  domain: string;
  domain_score: number;
  played_at: string;
  game_mode?: string | null;
  difficulty_level?: number;
  latency_ms?: number | null;
};

function canonicalDomain(domain: string) {
  const value = domain.trim().toUpperCase();
  if (value === "DAILY ROUTINE") return "ROUTINE";
  if (value === "PATTERNS") return "PATTERN";
  return value;
}

export function buildPatientAnalytics(baselineScore: number | null, sessions: PatientScore[]) {
  const chronological = [...sessions].sort((a, b) => Date.parse(a.played_at) - Date.parse(b.played_at));
  const recent = [...chronological].reverse().slice(0, 3);
  const recentAverage = recent.length === 3
    ? Math.round((recent.reduce((sum, session) => sum + Number(session.domain_score), 0) / 3) * 100) / 100
    : null;

  const domains = Object.fromEntries(analyticsDomains.map((domain) => [
    domain,
    chronological.filter((session) => canonicalDomain(session.domain) === domain).map((session) => ({
      id: session.id,
      domain_score: Number(session.domain_score),
      played_at: session.played_at,
    })),
  ]));

  return {
    games: Object.fromEntries([...gameModes.map((game) => game.id), "LEGACY_MEMORY"].map((mode) => [mode,
      chronological.filter((session) => resolveGameMode(session.domain, session.game_mode) === mode),
    ])),
    baseline_score: baselineScore,
    recent_three_session_average: recentAverage,
    decline_alert: baselineScore !== null && baselineScore > 0 && recentAverage !== null && recentAverage <= baselineScore * 0.85,
    domains,
  };
}
