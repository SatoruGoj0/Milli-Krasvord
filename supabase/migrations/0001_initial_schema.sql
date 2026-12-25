-- SözXana — Complete PostgreSQL / Supabase Migration
-- Covers all 27 tables specified in Section 37 with UUID PKs, constraints, indexes, and RLS.

create extension if not exists "pgcrypto";

-- 1. profiles
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  username text unique not null,
  display_name text not null default 'Oyunçu',
  avatar_url text,
  current_level integer not null default 1 check (current_level >= 1),
  total_points integer not null default 0 check (total_points >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 2. admin_profiles
create table if not exists public.admin_profiles (
  id uuid primary key references public.profiles(id) on delete cascade,
  role text not null check (role in ('super_admin', 'admin', 'editor')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 3. categories
create table if not exists public.categories (
  id uuid primary key default gen_random_uuid(),
  slug text unique not null,
  name text not null,
  description text not null default '',
  icon text not null default 'BookOpen',
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 4. questions
create table if not exists public.questions (
  id uuid primary key default gen_random_uuid(),
  category_id uuid not null references public.categories(id),
  full_clue text not null,
  short_clue text not null,
  answer text not null,
  normalized_answer text not null,
  answer_length integer not null check (answer_length >= 2 and answer_length <= 25),
  difficulty integer not null check (difficulty between 1 and 5),
  additional_hint text,
  review_status text not null default 'pending' check (review_status in ('pending', 'approved', 'rejected', 'archived')),
  is_active boolean not null default true,
  usage_count integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create unique index if not exists idx_questions_normalized_answer on public.questions (normalized_answer);

-- 5. crosswords
create table if not exists public.crosswords (
  id uuid primary key default gen_random_uuid(),
  slug text unique not null,
  level_number integer,
  title text not null,
  difficulty text not null check (difficulty in ('beginner', 'easy', 'medium', 'hard', 'expert', 'master')),
  rows integer not null check (rows between 3 and 25),
  columns integer not null check (columns between 3 and 25),
  status text not null default 'draft' check (status in ('draft', 'published', 'archived')),
  current_version integer not null default 1,
  created_by uuid references public.profiles(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 6. crossword_versions
create table if not exists public.crossword_versions (
  id uuid primary key default gen_random_uuid(),
  crossword_id uuid not null references public.crosswords(id) on delete cascade,
  version_number integer not null,
  payload jsonb not null,
  published_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (crossword_id, version_number)
);

-- 7. crossword_cells
create table if not exists public.crossword_cells (
  id uuid primary key default gen_random_uuid(),
  version_id uuid not null references public.crossword_versions(id) on delete cascade,
  row_index integer not null check (row_index >= 0),
  col_index integer not null check (col_index >= 0),
  cell_type text not null check (cell_type in ('answer', 'clue', 'double_clue', 'blocked', 'decorative')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (version_id, row_index, col_index)
);

-- 8. crossword_words
create table if not exists public.crossword_words (
  id uuid primary key default gen_random_uuid(),
  version_id uuid not null references public.crossword_versions(id) on delete cascade,
  question_id uuid references public.questions(id),
  clue_text text not null,
  short_clue text not null,
  clue_row integer not null,
  clue_col integer not null,
  clue_slot integer not null check (clue_slot in (0, 1)),
  start_row integer not null,
  start_col integer not null,
  direction text not null check (direction in ('RIGHT', 'LEFT', 'DOWN', 'UP')),
  arrow_type text not null,
  answer_length integer not null check (answer_length >= 2),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 9. crossword_solutions (PRIVATE — never exposed to public queries)
create table if not exists public.crossword_solutions (
  word_id uuid primary key references public.crossword_words(id) on delete cascade,
  normalized_answer text not null,
  display_answer text not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 10. game_sessions
create table if not exists public.game_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  crossword_id uuid not null references public.crosswords(id),
  version_number integer not null,
  mode text not null check (mode in ('classic', 'daily', 'category', 'time-attack', 'duel')),
  status text not null default 'active' check (status in ('active', 'paused', 'completed', 'abandoned')),
  started_at timestamptz not null default now(),
  completed_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 11. game_progress
create table if not exists public.game_progress (
  session_id uuid primary key references public.game_sessions(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  user_letters jsonb not null default '{}'::jsonb,
  revealed_cells jsonb not null default '[]'::jsonb,
  elapsed_seconds integer not null default 0,
  mistakes integer not null default 0,
  hints_used integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 12. game_results
create table if not exists public.game_results (
  id uuid primary key default gen_random_uuid(),
  session_id uuid unique not null references public.game_sessions(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  crossword_id uuid not null references public.crosswords(id),
  mode text not null,
  score integer not null check (score >= 0),
  completion_seconds integer not null check (completion_seconds >= 0),
  stars integer not null check (stars between 1 and 3),
  mistakes integer not null default 0,
  hints_used integer not null default 0,
  is_verified boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 13. user_statistics
create table if not exists public.user_statistics (
  user_id uuid primary key references public.profiles(id) on delete cascade,
  completed_puzzles integer not null default 0,
  total_words_solved integer not null default 0,
  total_play_time_seconds integer not null default 0,
  fastest_completion_seconds integer,
  accuracy_percent numeric(5,2) not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 14. wallets
create table if not exists public.wallets (
  user_id uuid primary key references public.profiles(id) on delete cascade,
  balance integer not null default 100 check (balance >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 15. wallet_transactions
create table if not exists public.wallet_transactions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  idempotency_key text unique not null,
  amount integer not null,
  reason text not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 16. hint_transactions
create table if not exists public.hint_transactions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  session_id uuid not null references public.game_sessions(id) on delete cascade,
  hint_type text not null check (hint_type in ('reveal_letter', 'show_mistakes', 'extra_hint', 'reveal_word')),
  cost integer not null check (cost >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 17. achievements
create table if not exists public.achievements (
  id uuid primary key default gen_random_uuid(),
  slug text unique not null,
  title text not null,
  description text not null,
  reward_coins integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 18. user_achievements
create table if not exists public.user_achievements (
  user_id uuid not null references public.profiles(id) on delete cascade,
  achievement_id uuid not null references public.achievements(id) on delete cascade,
  unlocked_at timestamptz not null default now(),
  reward_claimed boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  primary key (user_id, achievement_id)
);

-- 19. daily_challenges
create table if not exists public.daily_challenges (
  id uuid primary key default gen_random_uuid(),
  challenge_date date unique not null,
  crossword_id uuid not null references public.crosswords(id),
  reward_coins integer not null default 50,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 20. daily_completions
create table if not exists public.daily_completions (
  daily_challenge_id uuid not null references public.daily_challenges(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  score integer not null,
  completion_seconds integer not null,
  completed_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  primary key (daily_challenge_id, user_id)
);

-- 21. user_streaks
create table if not exists public.user_streaks (
  user_id uuid primary key references public.profiles(id) on delete cascade,
  current_streak integer not null default 0,
  best_streak integer not null default 0,
  last_completed_date date,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 22. leaderboard_entries
create table if not exists public.leaderboard_entries (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles(id) on delete cascade,
  period text not null check (period in ('daily', 'weekly', 'monthly', 'all_time')),
  period_key text not null,
  score integer not null default 0,
  completed_puzzles integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (user_id, period, period_key)
);

-- 23. multiplayer_matches
create table if not exists public.multiplayer_matches (
  id uuid primary key default gen_random_uuid(),
  invite_code text unique not null,
  crossword_id uuid not null references public.crosswords(id),
  status text not null default 'waiting' check (status in ('waiting', 'active', 'finished', 'cancelled')),
  started_at timestamptz,
  ended_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 24. multiplayer_participants
create table if not exists public.multiplayer_participants (
  match_id uuid not null references public.multiplayer_matches(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  progress_percent integer not null default 0,
  score integer not null default 0,
  finished_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  primary key (match_id, user_id)
);

-- 25. user_settings
create table if not exists public.user_settings (
  user_id uuid primary key references public.profiles(id) on delete cascade,
  theme text not null default 'light' check (theme in ('light', 'dark', 'system')),
  haptics boolean not null default true,
  auto_advance boolean not null default true,
  auto_check boolean not null default false,
  show_mistakes boolean not null default true,
  large_font boolean not null default false,
  animations boolean not null default true,
  keyboard_layout text not null default 'standard',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 26. app_settings
create table if not exists public.app_settings (
  key text primary key,
  value jsonb not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 27. admin_audit_logs
create table if not exists public.admin_audit_logs (
  id uuid primary key default gen_random_uuid(),
  admin_id uuid not null references public.admin_profiles(id),
  action text not null,
  entity_type text not null,
  entity_id text,
  details jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- Row Level Security
alter table public.profiles enable row level security;
alter table public.admin_profiles enable row level security;
alter table public.categories enable row level security;
alter table public.questions enable row level security;
alter table public.crosswords enable row level security;
alter table public.crossword_versions enable row level security;
alter table public.crossword_cells enable row level security;
alter table public.crossword_words enable row level security;
alter table public.crossword_solutions enable row level security;
alter table public.game_sessions enable row level security;
alter table public.game_progress enable row level security;
alter table public.game_results enable row level security;
alter table public.user_statistics enable row level security;
alter table public.wallets enable row level security;
alter table public.wallet_transactions enable row level security;
alter table public.hint_transactions enable row level security;
alter table public.achievements enable row level security;
alter table public.user_achievements enable row level security;
alter table public.daily_challenges enable row level security;
alter table public.daily_completions enable row level security;
alter table public.user_streaks enable row level security;
alter table public.leaderboard_entries enable row level security;
alter table public.multiplayer_matches enable row level security;
alter table public.multiplayer_participants enable row level security;
alter table public.user_settings enable row level security;
alter table public.app_settings enable row level security;
alter table public.admin_audit_logs enable row level security;

-- Public read policies (never expose crossword_solutions!)
create policy "Public read published crosswords" on public.crosswords for select using (status = 'published');
create policy "Public read active categories" on public.categories for select using (is_active = true);
create policy "Public read achievements" on public.achievements for select using (true);
create policy "Public read leaderboards" on public.leaderboard_entries for select using (true);
create policy "Public read daily challenges" on public.daily_challenges for select using (true);

-- User-owned policies
create policy "Users manage own profile" on public.profiles for select using (auth.uid() = id);
create policy "Users update own profile" on public.profiles for update using (auth.uid() = id);
create policy "Users read own sessions" on public.game_sessions for select using (auth.uid() = user_id);
create policy "Users read own progress" on public.game_progress for all using (auth.uid() = user_id);
create policy "Users read own results" on public.game_results for select using (auth.uid() = user_id);
create policy "Users read own wallet" on public.wallets for select using (auth.uid() = user_id);
create policy "Users read own wallet tx" on public.wallet_transactions for select using (auth.uid() = user_id);
create policy "Users manage own settings" on public.user_settings for all using (auth.uid() = user_id);
create policy "Users read own achievements" on public.user_achievements for select using (auth.uid() = user_id);
create policy "Users read own stats" on public.user_statistics for select using (auth.uid() = user_id);
create policy "Users read own streaks" on public.user_streaks for select using (auth.uid() = user_id);
