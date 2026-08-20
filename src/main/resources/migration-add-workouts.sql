-- Run this in Supabase SQL Editor AFTER the existing schema and app_users migration.
-- This migration is incremental and non-destructive.

-- Keep UserGoals aligned with the current JPA entity.
alter table user_goals
  add column if not exists maintenance_kcal numeric,
  add column if not exists deficit_kcal numeric,
  add column if not exists target_weight numeric;

-- ── WORKOUT PLANS ────────────────────────────────────────────────────
create table if not exists workout_plans (
  id          uuid primary key default uuid_generate_v4(),
  user_id     uuid not null references app_users(id) on delete cascade,
  name        text not null,
  created_at  timestamptz not null default now(),
  updated_at  timestamptz not null default now(),
  archived_at timestamptz,
  constraint chk_workout_plans_name_not_blank check (length(trim(name)) > 0)
);

create index if not exists idx_workout_plans_user_active_updated
  on workout_plans (user_id, archived_at, updated_at desc);

-- ── WORKOUT INTERVALS ────────────────────────────────────────────────
create table if not exists workout_intervals (
  id              uuid primary key default uuid_generate_v4(),
  workout_plan_id uuid not null references workout_plans(id) on delete cascade,
  position        int not null,
  activity        text not null,
  target_kind     text not null,
  target_value    double precision not null,
  constraint chk_workout_intervals_position check (position >= 0),
  constraint chk_workout_intervals_activity check (activity in ('RUN', 'WALK', 'EASY_RUN')),
  constraint chk_workout_intervals_target_kind check (target_kind in ('DISTANCE', 'TIME')),
  constraint chk_workout_intervals_target_value check (target_value > 0),
  constraint uk_workout_intervals_plan_position unique (workout_plan_id, position)
);

create index if not exists idx_workout_intervals_plan_position
  on workout_intervals (workout_plan_id, position);

-- ── WORKOUT SESSIONS ─────────────────────────────────────────────────
create table if not exists workout_sessions (
  id                     uuid primary key default uuid_generate_v4(),
  user_id                uuid not null references app_users(id) on delete cascade,
  workout_plan_id         uuid references workout_plans(id) on delete set null,
  local_id               uuid not null,
  started_at             timestamptz not null,
  ended_at               timestamptz not null,
  total_duration_seconds double precision not null,
  total_distance_meters  double precision not null,
  status                 text not null,
  created_at             timestamptz not null default now(),
  constraint uk_workout_sessions_user_local unique (user_id, local_id),
  constraint chk_workout_sessions_status check (status in ('COMPLETED', 'ENDED_EARLY')),
  constraint chk_workout_sessions_duration check (total_duration_seconds >= 0),
  constraint chk_workout_sessions_distance check (total_distance_meters >= 0),
  constraint chk_workout_sessions_time_order check (ended_at >= started_at)
);

create index if not exists idx_workout_sessions_user_started
  on workout_sessions (user_id, started_at desc);

-- ── WORKOUT INTERVAL RESULTS ─────────────────────────────────────────
create table if not exists workout_interval_results (
  id                         uuid primary key default uuid_generate_v4(),
  workout_session_id         uuid not null references workout_sessions(id) on delete cascade,
  interval_index             int not null,
  activity                   text not null,
  target_kind                text not null,
  target_value               double precision not null,
  completed_distance_meters  double precision not null,
  elapsed_seconds            double precision not null,
  completed                  boolean not null,
  constraint chk_workout_interval_results_index check (interval_index >= 0),
  constraint chk_workout_interval_results_activity check (activity in ('RUN', 'WALK', 'EASY_RUN')),
  constraint chk_workout_interval_results_target_kind check (target_kind in ('DISTANCE', 'TIME')),
  constraint chk_workout_interval_results_target_value check (target_value > 0),
  constraint chk_workout_interval_results_distance check (completed_distance_meters >= 0),
  constraint chk_workout_interval_results_elapsed check (elapsed_seconds >= 0),
  constraint uk_workout_interval_results_session_index unique (workout_session_id, interval_index)
);

create index if not exists idx_workout_interval_results_session_index
  on workout_interval_results (workout_session_id, interval_index);
