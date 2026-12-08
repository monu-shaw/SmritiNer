export const gameModes = [
  { id: "MEMORY", domain: "MEMORY", name: "Memory", color: "#4776d0" },
  { id: "ATTENTION", domain: "ATTENTION", name: "Attention", color: "#b47d18" },
  { id: "ROUTINE", domain: "ROUTINE", name: "Daily routine", color: "#31836d" },
  { id: "PATTERN", domain: "PATTERN", name: "Patterns", color: "#9860aa" },
  { id: "FAMILY_FACE", domain: "FAMILY_FACE", name: "Identify Family", color: "#bd6577" },
  { id: "WORDLIST_DELAYED", domain: "MEMORY", name: "Word list · Delayed", color: "#246f79" },
  { id: "PICTURES_FORWARD", domain: "MEMORY", name: "Picture sequence · Forward", color: "#a85119" },
  { id: "NBACK_PICTURES_1", domain: "MEMORY", name: "N-back · Pictures · 1 back", color: "#6760b5" },
] as const;
export type GameMode = (typeof gameModes)[number]["id"];
export const gameModeIds = gameModes.map((game) => game.id) as [GameMode, ...GameMode[]];

/** Missing MEMORY metadata is ambiguous: never guess which memory game it was. */
export function resolveGameMode(domain: string, mode?: string | null): GameMode | "LEGACY_MEMORY" | null {
  const normalized = domain.trim().toUpperCase().replace("DAILY ROUTINE", "ROUTINE").replace("PATTERNS", "PATTERN");
  if (mode) return gameModes.find((game) => game.id === mode && game.domain === normalized)?.id ?? null;
  if (normalized === "MEMORY") return "LEGACY_MEMORY";
  return gameModes.find((game) => game.id === normalized)?.id ?? null;
}
export function gameModeName(domain: string, mode?: string | null): string {
  const id = resolveGameMode(domain, mode);
  return id === "LEGACY_MEMORY" ? "Memory (legacy / unspecified game)" : gameModes.find((game) => game.id === id)?.name ?? "Cognitive activity";
}
