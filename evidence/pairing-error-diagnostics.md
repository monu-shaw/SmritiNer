# Pairing lookup diagnostics

- Reproduced a deployed HTTP 500 from the pairing endpoint with a test code; no patient data was changed.
- The previous logger discarded plain Supabase error objects because they were not JavaScript Error instances.
- Pairing now logs an allowlisted code and bounded, sanitized message server-side. It does not serialize the request, database details/hints, or whole error object. Recognizable credentials, URLs and pairing codes are redacted; this is not a universal sensitive-data detector.
- The public 500 response remains generic. Rate limiting and database access controls are unchanged.
- Validation: 22 Vitest tests passed, including four diagnostic regression tests; TypeScript check passed.
- Deployment is not performed by this change. Redeploy the updated web code, retry pairing once, and inspect the structured server log to identify the underlying database/configuration error. The underlying deployed lookup failure is not yet resolved.
