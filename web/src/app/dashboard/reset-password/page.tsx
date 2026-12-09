import Link from "next/link";
import { redirect } from "next/navigation";
import { createServerSupabase } from "@/lib/supabase/server";
import { getSupabaseConfig } from "@/lib/supabase/env";
import { ResetPasswordForm } from "./reset-password-form";

export default async function ResetPasswordPage() {
  if (!getSupabaseConfig().configured) redirect("/dashboard");

  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (!user || user.is_anonymous) redirect("/login");

  return (
    <main className="login-shell">
      <section className="login-card">
        <Link className="brand-lockup" href="/dashboard"><span className="brand-mark">s</span><span>smriti <b>NER</b></span></Link>
        <p className="eyebrow">CAREGIVER ACCOUNT</p>
        <h1>Reset password</h1>
        <p className="muted">Choose a new password with at least 8 characters.</p>
        <ResetPasswordForm />
      </section>
    </main>
  );
}
