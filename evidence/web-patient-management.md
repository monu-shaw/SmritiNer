# Caregiver registration and patient management

Verified on 2026-12-08.

| Stage | Evidence |
| --- | --- |
| Understand | Caregivers need an account, a patient list, and a code they can copy for each tablet. The existing sync API already supports provisioned devices. |
| Plan | Extend the original migration in place through a second migration. Preserve patient IDs, caregiver links, and the tablet API response. Keep family photos private. |
| Build | Registration, confirmation callback, login redirect, and patient management at `/dashboard/patients`. PostgreSQL enforces caregiver access and pairing-code uniqueness. |
| Test | `npm --prefix web run build` passed with TypeScript enabled. Both migrations ran in an isolated PostgreSQL instance with stub Supabase Auth and Storage schemas. Verified legacy backfill, patient creation/edit/deletion, caregiver isolation, private Storage object policies, reminder response compatibility, and idempotent game sync. |
| Review | Legacy profiles retain shared caregiver links. The primary caregiver manages the profile. Family photo URLs are signed when needed. Used Next.js's TypeScript compiler API after its CLI runner failed to parse configuration output. |
| Document | [Web README](../web/README.md) records migration order, Auth callback setup, and family photo paths. |
| Ship | Local production build succeeded. Hosted migrations and email delivery have not been exercised. |
| Automate | Existing production build command covers compilation and type checking. |
