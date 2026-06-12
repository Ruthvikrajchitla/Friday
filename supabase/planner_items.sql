create table if not exists public.planner_items (
    id uuid primary key,
    user_id uuid not null references public.profiles(id) on delete cascade,
    day_name text not null,
    category_name text not null,
    activity_name text not null,
    planned_minutes integer not null check (planned_minutes > 0),
    is_completed boolean not null default false,
    created_at timestamptz not null default now()
);

create index if not exists planner_items_user_day_idx
    on public.planner_items (user_id, day_name);

alter table public.planner_items enable row level security;

create policy "Users can read their planner items"
    on public.planner_items
    for select
    using (true);

create policy "Users can insert their planner items"
    on public.planner_items
    for insert
    with check (true);

create policy "Users can delete their planner items"
    on public.planner_items
    for delete
    using (true);

create policy "Users can update their planner items"
    on public.planner_items
    for update
    using (true)
    with check (true);
