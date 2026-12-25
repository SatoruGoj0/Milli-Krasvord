/**
 * Supabase configuration & integration adapter scaffold.
 * In Android offline mode without credentials, the app uses LocalGameRepository.
 */
export function isSupabaseConfigured(): boolean {
  return Boolean(
    process.env.NEXT_PUBLIC_SUPABASE_URL &&
      process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY
  );
}

export function getAppDataMode(): "local" | "supabase" {
  return isSupabaseConfigured() ? "supabase" : "local";
}
