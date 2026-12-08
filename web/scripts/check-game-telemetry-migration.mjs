// Run with an installed @electric-sql/pglite module entry path as the first argument.
// Uses isolated in-memory Postgres only; never reads .env or connects to hosted data.
import { readFile } from "node:fs/promises";
import { pathToFileURL } from "node:url";
import assert from "node:assert/strict";
const { PGlite } = await import(pathToFileURL(process.argv[2]).href);
const db = new PGlite();
try {
  const schema = await readFile(new URL("../supabase/migrations/001_initial_schema.sql", import.meta.url), "utf8");
  const table = schema.match(/create table public\.game_sessions \([\s\S]*?\n\);/)[0];
  const view = schema.match(/create view public\.latest_patient_activity[\s\S]*?order by patient_id, played_at desc, id desc;/)[0];
  await db.exec(`create table public.patients (id uuid primary key); ${table} ${view}
    alter table public.game_sessions enable row level security;
    create policy synthetic_policy on public.game_sessions for select using (false);
    insert into public.patients values ('00000000-0000-4000-8000-000000000001');
    insert into public.game_sessions (idempotency_key, patient_id, domain, accuracy, domain_score)
      values (gen_random_uuid(), '00000000-0000-4000-8000-000000000001', 'MEMORY', 80, 80);`);
  await db.exec(await readFile(new URL("../supabase/migrations/20261208225428_game_mode_telemetry.sql", import.meta.url), "utf8"));
  const legacy = await db.query("select game_mode, latency_ms from game_sessions");
  assert.deepEqual(legacy.rows, [{ game_mode: null, latency_ms: null }]);
  const insert = `insert into game_sessions (idempotency_key, patient_id, domain, game_mode, latency_ms, accuracy, domain_score)
    values (gen_random_uuid(), '00000000-0000-4000-8000-000000000001', $1, $2, $3, 100, 100)`;
  for (const [domain, mode] of [["MEMORY", "MEMORY"], ["ATTENTION", "ATTENTION"], ["ROUTINE", "ROUTINE"], ["PATTERN", "PATTERN"],
    ["FAMILY_FACE", "FAMILY_FACE"], ["MEMORY", "WORDLIST_DELAYED"], ["MEMORY", "PICTURES_FORWARD"], ["MEMORY", "NBACK_PICTURES_1"]]) {
    await db.query(insert, [domain, mode, 1234]);
  }
  for (const values of [["MEMORY", "ATTENTION", 1], ["MEMORY", "UNKNOWN", 1], ["MEMORY", "MEMORY", -1], ["MEMORY", "MEMORY", "9007199254740992"]]) {
    await assert.rejects(db.query(insert, values), /check constraint/);
  }
  assert.equal((await db.query("select count(*)::int as n from game_sessions")).rows[0].n, 9);
  await db.query("select game_mode from latest_patient_activity");
  assert.equal((await db.query("select relrowsecurity from pg_class where oid = 'game_sessions'::regclass")).rows[0].relrowsecurity, true);
  assert.equal((await db.query("select count(*)::int as n from pg_policies where tablename = 'game_sessions'")).rows[0].n, 1);
  assert.ok((await db.query("select reloptions from pg_class where oid = 'latest_patient_activity'::regclass")).rows[0].reloptions.includes("security_invoker=true"));
  await db.exec("create role synthetic_reader; grant usage on schema public to synthetic_reader; grant select on game_sessions, latest_patient_activity to synthetic_reader; set role synthetic_reader;");
  assert.equal((await db.query("select count(*)::int as n from latest_patient_activity")).rows[0].n, 0);
  await db.exec("reset role");
  console.log("PASS: migration, legacy preservation, all 8 modes, rejected invalid metadata, view and unchanged RLS/policy.");
} finally { await db.close(); }
