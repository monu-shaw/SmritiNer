-- Additive migration: existing records remain unchanged and policies remain in force.
begin;
set local lock_timeout = '5s';
alter table public.game_sessions
  add column game_mode text,
  add column latency_ms bigint;
alter table public.game_sessions
  add constraint game_sessions_latency_ms_check check (latency_ms between 0 and 9007199254740991),
  add constraint game_sessions_game_mode_check check (
    game_mode is null or
    (upper(domain) = 'MEMORY' and game_mode in ('MEMORY', 'WORDLIST_DELAYED', 'PICTURES_FORWARD', 'NBACK_PICTURES_1')) or
    (upper(domain) = 'ATTENTION' and game_mode = 'ATTENTION') or
    (upper(domain) = 'ROUTINE' and game_mode = 'ROUTINE') or
    (upper(domain) = 'PATTERN' and game_mode = 'PATTERN') or
    (upper(domain) = 'FAMILY_FACE' and game_mode = 'FAMILY_FACE')
  );
comment on column public.game_sessions.game_mode is 'Stable Android game identifier; null preserves ambiguous legacy results.';
comment on column public.game_sessions.latency_ms is 'Response latency in milliseconds; null means not recorded.';
create or replace view public.latest_patient_activity with (security_invoker = true) as
select distinct on (patient_id) patient_id, domain, domain_score, played_at, game_mode
from public.game_sessions
order by patient_id, played_at desc, id desc;
notify pgrst, 'reload schema';
commit;
