import Link from "next/link";
import { redirect } from "next/navigation";
import { createServerSupabase } from "@/lib/supabase/server";
import { getSupabaseConfig } from "@/lib/supabase/env";
import { SignInForm } from "./sign-in-form";

export default async function LoginPage({ searchParams }: { searchParams: Promise<{ confirmation?: string }> }) {
  const isConfigured = getSupabaseConfig().configured;

  const { confirmation } = await searchParams;
  if (isConfigured) {
    const supabase = await createServerSupabase();
    const { data: { user } } = await supabase.auth.getUser();
    if (user && !user.is_anonymous) redirect("/dashboard");
  }

  return (
    <main className="login-shell">
      <section className="login-card">
        <div className="brand-lockup"><span className="brand-mark">s</span><span>smriti <b>NER</b></span></div>
        <p className="eyebrow">CAREGIVER PORTAL</p>
        <h1>Welcome back</h1>
        <p className="muted">Sign in to view activity trends and keep daily plans up to date.</p>
        {confirmation === "failed" && <p className="form-error" role="alert">The confirmation link could not be opened. Use the browser you registered in, or sign in if your email is already confirmed.</p>}
        {isConfigured ? <SignInForm /> : (
          <div className="setup-notice">
            <strong>Supabase setup needed</strong>
            <p>Copy <code>.env.example</code> to <code>.env.local</code>, add your Supabase project URL and anon key, then restart the web app.</p>
          </div>
        )}
        {isConfigured && <p><Link href="/forgot-password">Forgot password?</Link></p>}
        <p>New caregiver? <Link href="/register">Create an account</Link></p>
        <p className="login-footnote">Patient activity summaries support caregiver conversations. They are not a diagnosis.</p>
      </section>
    </main>
  );
}
