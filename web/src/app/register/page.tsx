import Link from "next/link";
import { redirect } from "next/navigation";
import { getSupabaseConfig } from "@/lib/supabase/env";
import { createServerSupabase } from "@/lib/supabase/server";
import { RegisterForm } from "./register-form";

export default async function RegisterPage() {
  const configured = getSupabaseConfig().configured;
  if (configured) {
    const supabase = await createServerSupabase();
    const { data: { user } } = await supabase.auth.getUser();
    if (user && !user.is_anonymous) redirect("/dashboard");
  }

  return (
    <main className="login-shell">
      <section className="login-card">
        <Link className="brand-lockup" href="/"><span className="brand-mark">s</span><span>smriti <b>NER</b></span></Link>
        <h1>Create a caregiver account</h1>
        {configured ? <RegisterForm /> : <p role="status">Configure Supabase to enable registration.</p>}
        <p>Already registered? <Link href="/login">Sign in</Link></p>
      </section>
    </main>
  );
}
