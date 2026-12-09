begin;

alter table public.patients
drop constraint if exists patients_preferred_language_check,
add constraint patients_preferred_language_check
  check (preferred_language in ('as', 'mni', 'kha', 'lus', 'bn', 'hi', 'en'));

alter table public.reminders
drop constraint if exists reminders_locale_check,
add constraint reminders_locale_check
  check (locale in ('as', 'mni', 'kha', 'lus', 'bn', 'hi', 'en'));

commit;
