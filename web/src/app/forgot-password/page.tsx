import Link from "next/link";
import { redirect } from "next/navigation";
import { createServerSupabase } from "@/lib/supabase/server";
import { getSupabaseConfig } from "@/lib/supabase/env";
import { ForgotPasswordForm } from "./forgot-password-form";

export default async function ForgotPasswordPage() {
  if (!getSupabaseConfig().configured) redirect("/login");

  const supabase = await createServerSupabase();
  const { data: { user } } = await supabase.auth.getUser();
  if (user && !user.is_anonymous) redirect("/dashboard/reset-password");

  return (
    <main className="login-shell">
      <section className="login-card">
        <div className="brand-lockup"><span className="brand-mark">s</span><span>smriti <b>NER</b></span></div>
        <p className="eyebrow">CAREGIVER ACCOUNT</p>
        <h1>Forgot password?</h1>
        <p className="muted">Enter your email and we'll send you a secure reset link.</p>
        <ForgotPasswordForm />
        <p><Link href="/login">Back to sign in</Link></p>
      </section>
    </main>
  );
}
