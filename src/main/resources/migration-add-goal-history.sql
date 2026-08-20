-- Run this in Supabase SQL Editor after the existing nutrition schema and app_users migration.
-- This keeps per-date nutrition goals without changing historical meal logs.

create table if not exists user_goal_history (
  id               uuid primary key default uuid_generate_v4(),
  user_id          uuid not null references app_users(id) on delete cascade,
  effective_date   date not null,
  kcal             double precision not null,
  maintenance_kcal double precision,
  deficit_kcal     double precision,
  target_weight    double precision,
  protein          double precision not null,
  carbs            double precision not null,
  fats             double precision not null,
  water            double precision not null,
  fiber            double precision not null,
  created_at       timestamptz not null default now(),
  updated_at       timestamptz not null default now(),
  constraint uk_user_goal_history_user_effective_date unique (user_id, effective_date),
  constraint chk_user_goal_history_kcal check (kcal > 0),
  constraint chk_user_goal_history_protein check (protein >= 0),
  constraint chk_user_goal_history_carbs check (carbs >= 0),
  constraint chk_user_goal_history_fats check (fats >= 0),
  constraint chk_user_goal_history_water check (water >= 0),
  constraint chk_user_goal_history_fiber check (fiber >= 0)
);

create index if not exists idx_user_goal_history_user_effective_date
  on user_goal_history (user_id, effective_date desc);

insert into user_goal_history (
  user_id,
  effective_date,
  kcal,
  maintenance_kcal,
  deficit_kcal,
  target_weight,
  protein,
  carbs,
  fats,
  water,
  fiber
)
select
  user_id,
  current_date,
  kcal,
  maintenance_kcal,
  deficit_kcal,
  target_weight,
  protein,
  carbs,
  fats,
  water,
  fiber
from user_goals
on conflict (user_id, effective_date) do nothing;
