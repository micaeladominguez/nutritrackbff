-- Run this in Supabase SQL Editor after migration-add-goal-history.sql.
-- This replaces the first wide nutrition_goal_periods table with a flexible model:
-- periods -> day types -> goal key/value rows.

create extension if not exists btree_gist;

drop table if exists nutrition_goal_periods cascade;

create table nutrition_goal_periods (
  id          uuid primary key default uuid_generate_v4(),
  user_id     uuid not null references app_users(id) on delete cascade,
  name        text not null,
  start_date  date not null,
  end_date    date not null,
  created_at  timestamptz not null default now(),
  updated_at  timestamptz not null default now(),
  constraint chk_nutrition_goal_period_dates check (end_date >= start_date)
);

create table nutrition_goal_day_types (
  id          uuid primary key default uuid_generate_v4(),
  period_id   uuid not null references nutrition_goal_periods(id) on delete cascade,
  type        text not null,
  weekdays    text not null default '',
  created_at  timestamptz not null default now(),
  updated_at  timestamptz not null default now(),
  constraint chk_nutrition_goal_day_types_type check (type in ('base', 'training')),
  constraint uk_nutrition_goal_day_types_period_type unique (period_id, type)
);

create table nutrition_goal_values (
  id           uuid primary key default uuid_generate_v4(),
  day_type_id  uuid not null references nutrition_goal_day_types(id) on delete cascade,
  key          text not null,
  value        double precision not null,
  unit         text not null,
  created_at   timestamptz not null default now(),
  updated_at   timestamptz not null default now(),
  constraint chk_nutrition_goal_values_key check (
    key in (
      'kcal',
      'maintenance_kcal',
      'deficit_kcal',
      'target_weight',
      'protein',
      'carbs',
      'fats',
      'water',
      'fiber'
    )
  ),
  constraint chk_nutrition_goal_values_unit check (unit in ('kcal', 'g', 'ml', 'kg')),
  constraint chk_nutrition_goal_values_non_negative check (
    (key = 'kcal' and value > 0)
    or (key <> 'kcal' and value >= 0)
  ),
  constraint uk_nutrition_goal_values_day_type_key unique (day_type_id, key)
);

create index idx_nutrition_goal_periods_user_start_date
  on nutrition_goal_periods (user_id, start_date desc);

create index idx_nutrition_goal_day_types_period
  on nutrition_goal_day_types (period_id);

create index idx_nutrition_goal_values_day_type
  on nutrition_goal_values (day_type_id);

alter table nutrition_goal_periods
  add constraint excl_nutrition_goal_periods_user_date_overlap
  exclude using gist (
    user_id with =,
    daterange(start_date, end_date, '[]') with &&
  );
