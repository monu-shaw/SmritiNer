"use client";

import { useState } from "react";
import { createBrowserSupabase } from "@/lib/supabase/browser";

export function ForgotPasswordForm() {
  const [error, setError] = useState<string | null>(null);
  const [sent, setSent] = useState(false);
  const [busy, setBusy] = useState(false);

  async function sendReset(formData: FormData) {
    setBusy(true);
    setError(null);
    setSent(false);
    try {
      const supabase = createBrowserSupabase();
      const email = String(formData.get("email") ?? "").trim();
      const { error: resetError } = await supabase.auth.resetPasswordForEmail(email, {
        redirectTo: `${window.location.origin}/auth/callback?next=/dashboard/reset-password`,
      });
      if (resetError) throw resetError;
      setSent(true);
    } catch {
      setError("We could not send the reset email. Please check the email address and try again.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <form action={sendReset} className="form-stack">
      <label>Email address<input name="email" type="email" autoComplete="email" required /></label>
      {error && <p className="form-error" role="alert">{error}</p>}
      {sent && <p className="form-success" role="status">If an account exists for that email, reset instructions have been sent.</p>}
      <button className="button button-primary" disabled={busy}>{busy ? "Sending…" : "Send reset link"}</button>
    </form>
  );
}
