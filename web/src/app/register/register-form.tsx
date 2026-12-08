"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { createBrowserSupabase } from "@/lib/supabase/browser";

export function RegisterForm() {
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [emailSent, setEmailSent] = useState(false);

  async function register(formData: FormData) {
    setError("");
    const fullName = String(formData.get("fullName") ?? "").trim();
    if (!fullName) {
      setError("Enter your full name.");
      return;
    }

    setBusy(true);
    try {
      const supabase = createBrowserSupabase();
      const { data, error } = await supabase.auth.signUp({
        email: String(formData.get("email") ?? "").trim(),
        password: String(formData.get("password") ?? ""),
        options: {
          data: { full_name: fullName, phone: String(formData.get("phone") ?? "").trim() || null },
          emailRedirectTo: new URL("/auth/callback", window.location.origin).href,
        },
      });
      if (error) throw error;
      if (data.session) {
        router.replace("/dashboard");
        router.refresh();
      } else {
        setEmailSent(true);
      }
    } catch {
      setError("Registration failed. Check your details and try again.");
    } finally {
      setBusy(false);
    }
  }

  if (emailSent) return <p role="status">Check your email and open the confirmation link in this browser.</p>;

  return (
    <form action={register} className="form-stack">
      <label>Full name<input name="fullName" autoComplete="name" maxLength={120} required /></label>
      <label>Email address<input name="email" type="email" autoComplete="email" required /></label>
      <label>Phone (optional)<input name="phone" type="tel" autoComplete="tel" maxLength={32} /></label>
      <label>Password<input name="password" type="password" autoComplete="new-password" minLength={8} required /></label>
      {error && <p className="form-error" role="alert">{error}</p>}
      <button className="button button-primary" disabled={busy}>{busy ? "Registering…" : "Register"}</button>
    </form>
  );
}
