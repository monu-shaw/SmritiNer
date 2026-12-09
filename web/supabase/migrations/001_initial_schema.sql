-- Smriti NER (SIH26003) — standalone Supabase schema
-- Apply this file once to a fresh Supabase project.
-- It includes the caregiver portal schema, Android sync support, RLS, and Storage.

begin;

create type public.game_domain as enum ('MEMORY', 'ATTENTION', 'ROUTINE', 'PATTERN', 'FAMILY_FACE');
create type public.reminder_category as enum ('MEDICINE', 'HYDRATION', 'DAILY_ACTIVITY', 'APPOINTMENT');

create table public.caregivers (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text not null check (char_length(btrim(full_name)) between 1 and 120),
  phone text check (phone is null or char_length(phone) <= 32),
  created_at timestamptz not null default now()
);

create table public.patients (
  id uuid primary key default gen_random_uuid(),
  caregiver_id uuid not null references public.caregivers(id) on delete cascade,
  full_name text not null check (char_length(btrim(full_name)) between 1 and 120),
  age integer check (age between 0 and 130),
  preferred_language text not null default 'as' check (preferred_language in ('as', 'mni', 'kha', 'lus', 'bn', 'hi', 'en')),
  pairing_code varchar(6) not null unique check (pairing_code ~ '^[A-Z2-9]{6}$' and pairing_code !~ '[OI10]'),
  baseline_score numeric,
  created_at timestamptz not null default now()
);

create table public.patient_caregivers (
  patient_id uuid not null references public.patients(id) on delete cascade,
  caregiver_id uuid not null references public.caregivers(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (patient_id, caregiver_id)
);

create table public.patient_devices (
  id uuid primary key default gen_random_uuid(),
  patient_id uuid not null references public.patients(id) on delete cascade,
  auth_user_id uuid not null references auth.users(id) on delete cascade,
  device_label text,
  active boolean not null default true,
  created_at timestamptz not null default now(),
  unique (patient_id, auth_user_id)
);

create table public.game_configs (
  id uuid primary key default gen_random_uuid(),
  patient_id uuid not null references public.patients(id) on delete cascade,
  domain public.game_domain not null,
  difficulty_level integer not null default 1 check (difficulty_level between 1 and 10),
  ai_generated_payload jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now(),
  unique (patient_id, domain)
);

create table public.family_cards (
  id uuid primary key default gen_random_uuid(),
  patient_id uuid not null references public.patients(id) on delete cascade,
  image_url text not null,
  person_name text not null check (char_length(btrim(person_name)) between 1 and 120),
  relationship text not null check (char_length(btrim(relationship)) between 1 and 80),
  distractor_options jsonb not null default '[]'::jsonb check (jsonb_typeof(distractor_options) = 'array'),
  created_at timestamptz not null default now()
);

create table public.reminders (
  id uuid primary key default gen_random_uuid(),
  patient_id uuid not null references public.patients(id) on delete cascade,
  title text not null,
  category public.reminder_category not null,
  time_hhmm varchar(5) not null check (time_hhmm ~ '^([01][0-9]|2[0-3]):[0-5][0-9]$'),
  days_of_week jsonb not null default '[]'::jsonb check (jsonb_typeof(days_of_week) = 'array'),
  voice_text text not null default '',
  locale text not null default 'en' check (locale in ('as', 'mni', 'kha', 'lus', 'bn', 'hi', 'en')),
  is_active boolean not null default true,
  updated_at timestamptz not null default now()
);

create table public.game_sessions (
  id uuid primary key default gen_random_uuid(),
  idempotency_key uuid not null unique,
  patient_id uuid not null references public.patients(id) on delete cascade,
  domain text not null check (upper(domain) in ('MEMORY', 'ATTENTION', 'ROUTINE', 'PATTERN', 'FAMILY_FACE')),
  difficulty_level integer not null default 1 check (difficulty_level between 1 and 10),
  accuracy numeric not null check (accuracy between 0 and 100),
  domain_score numeric not null check (domain_score between 0 and 100),
  hints_used integer not null default 0 check (hints_used >= 0),
  played_at timestamptz not null default now()
);

create table public.reminder_logs (
  id uuid primary key,
  patient_id uuid not null references public.patients(id) on delete cascade,
  reminder_id uuid not null references public.reminders(id) on delete cascade,
  completed_at timestamptz not null default now()
);

create table public.sync_events (
  id uuid primary key default gen_random_uuid(),
  idempotency_key uuid not null unique,
  patient_id uuid not null references public.patients(id) on delete cascade,
  event_type text not null check (event_type in ('game_session.completed', 'reminder.completed')),
  payload jsonb not null,
  occurred_at timestamptz not null default now(),
  created_at timestamptz not null default now()
);

create table public.adaptive_parameters (
  patient_id uuid not null references public.patients(id) on delete cascade,
  domain public.game_domain not null,
  difficulty_level integer not null default 1 check (difficulty_level between 1 and 10),
  updated_at timestamptz not null default now(),
  primary key (patient_id, domain)
);

create index patients_caregiver_idx on public.patients(caregiver_id);
create index patient_caregivers_caregiver_idx on public.patient_caregivers(caregiver_id, patient_id);
create index reminders_patient_time_idx on public.reminders(patient_id, time_hhmm);
create index game_sessions_patient_latest_idx on public.game_sessions(patient_id, played_at desc, id);
create index sync_events_patient_latest_idx on public.sync_events(patient_id, occurred_at desc);
create index family_cards_patient_idx on public.family_cards(patient_id);

create view public.latest_patient_activity
with (security_invoker = true)
as
select distinct on (patient_id)
  patient_id,
  domain,
  domain_score,
  played_at
from public.game_sessions
order by patient_id, played_at desc, id desc;

create function public.create_caregiver_profile()
returns trigger language plpgsql security definer set search_path = public, pg_temp
as $$
begin
  insert into public.caregivers (id, full_name, phone)
  values (
    new.id,
    left(coalesce(nullif(btrim(new.raw_user_meta_data ->> 'full_name'), ''), 'Caregiver'), 120),
    left(nullif(btrim(new.raw_user_meta_data ->> 'phone'), ''), 32)
  )
  on conflict (id) do nothing;
  return new;
end;
$$;

revoke all on function public.create_caregiver_profile() from public, anon, authenticated;
create trigger smriti_create_caregiver after insert on auth.users
for each row execute function public.create_caregiver_profile();

create function public.link_patient_owner()
returns trigger language plpgsql security definer set search_path = public, pg_temp
as $$
begin
  insert into public.patient_caregivers (patient_id, caregiver_id)
  values (new.id, new.caregiver_id)
  on conflict do nothing;
  return new;
end;
$$;

revoke all on function public.link_patient_owner() from public, anon, authenticated;
create trigger smriti_link_patient_owner after insert or update of caregiver_id on public.patients
for each row execute function public.link_patient_owner();

create function public.sync_patient_events(p_events jsonb)
returns jsonb language plpgsql security definer set search_path = public, pg_temp
as $$
declare
  linked_patient uuid;
  event jsonb;
  event_key uuid;
  accepted_count integer := 0;
  duplicate_count integer := 0;
begin
  if auth.uid() is null then raise exception 'authentication_required' using errcode = '42501'; end if;
  select pd.patient_id into linked_patient from public.patient_devices pd
  where pd.auth_user_id = auth.uid() and pd.active order by pd.created_at limit 1;
  if linked_patient is null then raise exception 'device_not_linked' using errcode = '42501'; end if;
  if jsonb_typeof(p_events) <> 'array' or jsonb_array_length(p_events) not between 1 and 100 then
    raise exception 'invalid_event_batch' using errcode = '22023';
  end if;

  for event in select value from jsonb_array_elements(p_events)
  loop
    event_key := (event ->> 'idempotencyKey')::uuid;
    insert into public.sync_events (idempotency_key, patient_id, event_type, payload, occurred_at)
    values (event_key, linked_patient, event ->> 'eventType', event -> 'payload',
      to_timestamp(((event ->> 'createdAtEpochMillis')::numeric) / 1000.0))
    on conflict (idempotency_key) do nothing;

    if found then
      accepted_count := accepted_count + 1;
      if event ->> 'eventType' = 'game_session.completed' then
        insert into public.game_sessions (
          id, idempotency_key, patient_id, domain, difficulty_level, accuracy, domain_score, hints_used, played_at
        ) values (
          coalesce((event -> 'payload' ->> 'session_id')::uuid, gen_random_uuid()), event_key, linked_patient,
          event -> 'payload' ->> 'domain', coalesce((event -> 'payload' ->> 'difficulty_level')::integer, 1),
          round((100.0 * (event -> 'payload' ->> 'correct_answers')::numeric /
            nullif((event -> 'payload' ->> 'question_count')::numeric, 0))::numeric, 2),
          round((100.0 * (event -> 'payload' ->> 'correct_answers')::numeric /
            nullif((event -> 'payload' ->> 'question_count')::numeric, 0))::numeric, 2),
          coalesce((event -> 'payload' ->> 'hints_used')::integer, 0),
          to_timestamp(((event -> 'payload' ->> 'completed_at_epoch_ms')::numeric) / 1000.0)
        ) on conflict (idempotency_key) do nothing;
      elsif event ->> 'eventType' = 'reminder.completed' then
        insert into public.reminder_logs (id, patient_id, reminder_id, completed_at)
        values ((event -> 'payload' ->> 'log_id')::uuid, linked_patient,
          (event -> 'payload' ->> 'reminder_id')::uuid,
          to_timestamp(((event -> 'payload' ->> 'completed_at_epoch_ms')::numeric) / 1000.0))
        on conflict (id) do nothing;
      end if;
    else
      duplicate_count := duplicate_count + 1;
    end if;
  end loop;
  return jsonb_build_object('patientId', linked_patient, 'accepted', accepted_count, 'duplicates', duplicate_count);
end;
$$;

revoke all on function public.sync_patient_events(jsonb) from public, anon, authenticated;

create function public.get_patient_sync_config()
returns jsonb language plpgsql security definer set search_path = public, pg_temp
as $$
declare linked_patient uuid;
begin
  if auth.uid() is null then raise exception 'authentication_required' using errcode = '42501'; end if;
  select pd.patient_id into linked_patient from public.patient_devices pd
  where pd.auth_user_id = auth.uid() and pd.active order by pd.created_at limit 1;
  if linked_patient is null then raise exception 'device_not_linked' using errcode = '42501'; end if;
  return jsonb_build_object(
    'patientId', linked_patient,
    'reminders', coalesce((select jsonb_agg(jsonb_build_object(
      'id', r.id, 'title', r.title, 'details', r.voice_text, 'category', r.category::text,
      'localTime', r.time_hhmm, 'locale', r.locale, 'active', r.is_active) order by r.time_hhmm)
      from public.reminders r where r.patient_id = linked_patient), '[]'::jsonb),
    'adaptiveParameters', coalesce((select jsonb_agg(jsonb_build_object(
      'domain', ap.domain::text, 'difficultyLevel', ap.difficulty_level, 'updatedAt', ap.updated_at)
      order by ap.domain) from public.adaptive_parameters ap where ap.patient_id = linked_patient), '[]'::jsonb)
  );
end;
$$;

revoke all on function public.get_patient_sync_config() from public, anon, authenticated;

alter table public.caregivers enable row level security;
alter table public.patients enable row level security;
alter table public.patient_caregivers enable row level security;
alter table public.patient_devices enable row level security;
alter table public.game_configs enable row level security;
alter table public.family_cards enable row level security;
alter table public.reminders enable row level security;
alter table public.game_sessions enable row level security;
alter table public.reminder_logs enable row level security;
alter table public.sync_events enable row level security;
alter table public.adaptive_parameters enable row level security;

create policy caregivers_self on public.caregivers for all to authenticated
using (id = (select auth.uid())) with check (id = (select auth.uid()));
create policy patients_linked_read on public.patients for select to authenticated
using (exists (select 1 from public.patient_caregivers pc where pc.patient_id = id and pc.caregiver_id = (select auth.uid())));
create policy patients_primary_insert on public.patients for insert to authenticated
with check (caregiver_id = (select auth.uid()));
create policy patients_primary_update on public.patients for update to authenticated
using (caregiver_id = (select auth.uid())) with check (caregiver_id = (select auth.uid()));
create policy patients_primary_delete on public.patients for delete to authenticated
using (caregiver_id = (select auth.uid()));
create policy patient_caregivers_self on public.patient_caregivers for select to authenticated
using (caregiver_id = (select auth.uid()));
create policy game_configs_caregiver on public.game_configs for all to authenticated
using (exists (select 1 from public.patient_caregivers pc where pc.patient_id = game_configs.patient_id and pc.caregiver_id = (select auth.uid())))
with check (exists (select 1 from public.patient_caregivers pc where pc.patient_id = game_configs.patient_id and pc.caregiver_id = (select auth.uid())));
create policy family_cards_caregiver on public.family_cards for all to authenticated
using (exists (select 1 from public.patient_caregivers pc where pc.patient_id = family_cards.patient_id and pc.caregiver_id = (select auth.uid())))
with check (exists (select 1 from public.patient_caregivers pc where pc.patient_id = family_cards.patient_id and pc.caregiver_id = (select auth.uid())));
create policy reminders_caregiver on public.reminders for all to authenticated
using (exists (select 1 from public.patient_caregivers pc where pc.patient_id = reminders.patient_id and pc.caregiver_id = (select auth.uid())))
with check (exists (select 1 from public.patient_caregivers pc where pc.patient_id = reminders.patient_id and pc.caregiver_id = (select auth.uid())));
create policy game_sessions_caregiver_read on public.game_sessions for select to authenticated
using (exists (select 1 from public.patient_caregivers pc where pc.patient_id = game_sessions.patient_id and pc.caregiver_id = (select auth.uid())));
create policy reminder_logs_caregiver_read on public.reminder_logs for select to authenticated
using (exists (select 1 from public.patient_caregivers pc where pc.patient_id = reminder_logs.patient_id and pc.caregiver_id = (select auth.uid())));
create policy sync_events_caregiver_read on public.sync_events for select to authenticated
using (exists (select 1 from public.patient_caregivers pc where pc.patient_id = sync_events.patient_id and pc.caregiver_id = (select auth.uid())));
create policy adaptive_parameters_caregiver on public.adaptive_parameters for all to authenticated
using (exists (select 1 from public.patient_caregivers pc where pc.patient_id = adaptive_parameters.patient_id and pc.caregiver_id = (select auth.uid())))
with check (exists (select 1 from public.patient_caregivers pc where pc.patient_id = adaptive_parameters.patient_id and pc.caregiver_id = (select auth.uid())));

grant select, insert, update, delete on public.caregivers, public.patients to authenticated;
grant select on public.patient_caregivers, public.game_sessions, public.reminder_logs, public.sync_events to authenticated;
grant select, insert, update, delete on public.game_configs, public.family_cards, public.reminders, public.adaptive_parameters to authenticated;
grant select on public.latest_patient_activity to authenticated;
grant execute on function public.sync_patient_events(jsonb), public.get_patient_sync_config() to authenticated;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('family-photos', 'family-photos', false, 5242880, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do update set public = excluded.public, file_size_limit = excluded.file_size_limit, allowed_mime_types = excluded.allowed_mime_types;

create policy family_photos_caregiver_insert on storage.objects for insert to authenticated
with check (bucket_id = 'family-photos' and (storage.foldername(name))[1] = (select auth.uid())::text
  and exists (select 1 from public.caregivers c where c.id = (select auth.uid())));
create policy family_photos_caregiver_read on storage.objects for select to authenticated
using (bucket_id = 'family-photos' and (storage.foldername(name))[1] = (select auth.uid())::text);
create policy family_photos_caregiver_update on storage.objects for update to authenticated
using (bucket_id = 'family-photos' and (storage.foldername(name))[1] = (select auth.uid())::text)
with check (bucket_id = 'family-photos' and (storage.foldername(name))[1] = (select auth.uid())::text);
create policy family_photos_caregiver_delete on storage.objects for delete to authenticated
using (bucket_id = 'family-photos' and (storage.foldername(name))[1] = (select auth.uid())::text);

commit;
