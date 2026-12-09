"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { createBrowserSupabase } from "@/lib/supabase/browser";

export function ResetPasswordForm() {
  const router = useRouter();
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState(false);
  const [busy, setBusy] = useState(false);

  async function resetPassword(formData: FormData) {
    const password = String(formData.get("password") ?? "");
    const confirmation = String(formData.get("confirmation") ?? "");

    if (password !== confirmation) {
      setError("Passwords do not match.");
      return;
    }

    setBusy(true);
    setError(null);
    setSuccess(false);
    try {
      const supabase = createBrowserSupabase();
      const { error: updateError } = await supabase.auth.updateUser({ password });
      if (updateError) throw updateError;
      setSuccess(true);
      router.refresh();
    } catch {
      setError("We could not update your password. Please try again.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <form action={resetPassword} className="form-stack">
      <label>New password<input name="password" type="password" autoComplete="new-password" minLength={8} required /></label>
      <label>Confirm new password<input name="confirmation" type="password" autoComplete="new-password" minLength={8} required /></label>
      {error && <p className="form-error" role="alert">{error}</p>}
      {success && <p className="form-success" role="status">Password updated successfully.</p>}
      <button className="button button-primary" disabled={busy}>{busy ? "Updating…" : "Update password"}</button>
      <button className="button" type="button" onClick={() => router.push("/dashboard")}>Back to dashboard</button>
    </form>
  );
}
