"use client";

import { useRouter } from "next/navigation";
import { createBrowserSupabase } from "@/lib/supabase/browser";

export function SignOutButton() {
  const router = useRouter();
  return (
    <button className="nav-signout" onClick={async () => {
      await createBrowserSupabase().auth.signOut();
      router.replace("/login");
      router.refresh();
    }}>Sign out</button>
  );
}
