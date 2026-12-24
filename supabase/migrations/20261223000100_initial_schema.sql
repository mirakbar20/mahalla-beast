-- Mahalla Beast — core schema
-- Localized text columns are jsonb objects: {"ru": "...", "uz": "...", "en": "..."}
-- gen_random_uuid() is built into PostgreSQL 13+ (no extension required).

-- ---------------------------------------------------------------------------
-- Shared trigger helpers
-- ---------------------------------------------------------------------------

create or replace function public._set_updated_at()
returns trigger
language plpgsql
as $$
begin
    new.updated_at = now();
    return new;
end;
$$;

-- ---------------------------------------------------------------------------
-- Geography & profiles
-- ---------------------------------------------------------------------------

create table if not exists public.countries (
    id uuid primary key default gen_random_uuid(),
    code text not null unique,
    names jsonb not null default '{}'::jsonb,
    is_active boolean not null default true,
    created_at timestamptz not null default now()
);

create table if not exists public.cities (
    id uuid primary key default gen_random_uuid(),
    country_id uuid not null references public.countries(id) on delete cascade,
    names jsonb not null default '{}'::jsonb,
    is_active boolean not null default true,
    created_at timestamptz not null default now()
);
create index if not exists cities_country_idx on public.cities(country_id);

create table if not exists public.districts (
    id uuid primary key default gen_random_uuid(),
    city_id uuid not null references public.cities(id) on delete cascade,
    slug text not null unique,
    names jsonb not null default '{}'::jsonb,
    description jsonb not null default '{}'::jsonb,
    level integer not null default 1 check (level >= 1),
    total_xp integer not null default 0 check (total_xp >= 0),
    egg_threshold integer not null default 50 check (egg_threshold > 0),
    settings jsonb not null default '{}'::jsonb,
    is_active boolean not null default true,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz
);
create index if not exists districts_city_idx on public.districts(city_id);
create trigger districts_updated_at before update on public.districts
for each row execute function public._set_updated_at();

create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    username text,
    display_name text not null default '',
    avatar_url text,
    country_id uuid references public.countries(id),
    city_id uuid references public.cities(id),
    district_id uuid references public.districts(id),
    role text not null default 'user' check (role in ('user', 'moderator', 'admin')),
    is_profile_public boolean not null default true,
    district_changed_at timestamptz,
    onboarded_at timestamptz,
    last_active_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz
);
create unique index if not exists profiles_username_lower_uidx
    on public.profiles (lower(username)) where username is not null;
create index if not exists profiles_district_idx on public.profiles(district_id);
create trigger profiles_updated_at before update on public.profiles
for each row execute function public._set_updated_at();

create table if not exists public.user_settings (
    user_id uuid primary key references public.profiles(id) on delete cascade,
    language text not null default 'ru' check (language in ('ru', 'uz', 'en')),
    theme text not null default 'system' check (theme in ('system', 'light', 'dark')),
    graphics_mode text not null default 'balanced' check (graphics_mode in ('high', 'balanced', 'performance')),
    notifications jsonb not null default '{"enabled":true,"tasks":true,"events":true,"district":true}'::jsonb,
    updated_at timestamptz not null default now()
);
create trigger user_settings_updated_at before update on public.user_settings
for each row execute function public._set_updated_at();

create table if not exists public.district_members (
    id uuid primary key default gen_random_uuid(),
    district_id uuid not null references public.districts(id) on delete cascade,
    user_id uuid not null references public.profiles(id) on delete cascade,
    role text not null default 'resident' check (role in ('resident', 'elder')),
    joined_at timestamptz not null default now(),
    left_at timestamptz,
    contribution_xp integer not null default 0 check (contribution_xp >= 0)
);
create unique index if not exists district_members_active_uidx
    on public.district_members(district_id, user_id) where left_at is null;
create index if not exists district_members_user_idx on public.district_members(user_id);

-- ---------------------------------------------------------------------------
-- Beast domain
-- ---------------------------------------------------------------------------

create table if not exists public.beast_species (
    id uuid primary key default gen_random_uuid(),
    code text not null unique,
    names jsonb not null default '{}'::jsonb,
    descriptions jsonb not null default '{}'::jsonb,
    rarity text not null default 'common',
    palette jsonb not null default '{"primary":"#3F7D5B","secondary":"#E7B75B","accent":"#F4E3C1","glow":"#8BD3A8"}'::jsonb,
    traits jsonb not null default '{"horn":"none","ears":"round","tail":"short","pattern":"plain","eyes":"round"}'::jsonb,
    base_stats jsonb not null default '{}'::jsonb,
    is_active boolean not null default true,
    created_at timestamptz not null default now()
);

create table if not exists public.beasts (
    id uuid primary key default gen_random_uuid(),
    district_id uuid not null unique references public.districts(id) on delete cascade,
    species_id uuid not null references public.beast_species(id),
    name text not null default '',
    level integer not null default 1 check (level >= 1),
    xp integer not null default 0 check (xp >= 0),
    stage text not null default 'baby' check (stage in ('egg', 'baby', 'young', 'adult', 'advanced')),
    mood integer not null default 80 check (mood between 0 and 100),
    energy integer not null default 80 check (energy between 0 and 100),
    appearance jsonb not null default '{}'::jsonb,
    last_interaction_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create trigger beasts_updated_at before update on public.beasts
for each row execute function public._set_updated_at();

create table if not exists public.beast_dna (
    id uuid primary key default gen_random_uuid(),
    beast_id uuid not null unique references public.beasts(id) on delete cascade,
    genes jsonb not null default '{}'::jsonb,
    seed text,
    created_at timestamptz not null default now()
);

create table if not exists public.catalog_items (
    id uuid primary key default gen_random_uuid(),
    code text not null unique,
    category text not null check (category in ('skin', 'accessory', 'effect', 'theme', 'decoration')),
    rarity text not null default 'common',
    name jsonb not null default '{}'::jsonb,
    description jsonb not null default '{}'::jsonb,
    currency text not null default 'coins' check (currency in ('coins', 'crystals')),
    price integer not null default 0 check (price >= 0),
    preview_key text,
    metadata jsonb not null default '{}'::jsonb,
    available_from timestamptz,
    available_to timestamptz,
    is_active boolean not null default true,
    created_at timestamptz not null default now()
);

create table if not exists public.beast_items (
    id uuid primary key default gen_random_uuid(),
    beast_id uuid not null references public.beasts(id) on delete cascade,
    item_id uuid not null references public.catalog_items(id) on delete cascade,
    slot text,
    equipped boolean not null default false,
    acquired_at timestamptz not null default now(),
    unique (beast_id, item_id)
);

create table if not exists public.beast_events (
    id uuid primary key default gen_random_uuid(),
    beast_id uuid not null references public.beasts(id) on delete cascade,
    type text not null,
    payload jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);
create index if not exists beast_events_beast_idx on public.beast_events(beast_id, created_at desc);

create table if not exists public.beast_diary_entries (
    id uuid primary key default gen_random_uuid(),
    beast_id uuid not null references public.beasts(id) on delete cascade,
    district_id uuid not null references public.districts(id) on delete cascade,
    event_type text not null,
    title jsonb not null default '{}'::jsonb,
    body jsonb not null default '{}'::jsonb,
    illustration_key text,
    payload jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);
create index if not exists beast_diary_district_idx on public.beast_diary_entries(district_id, created_at desc);

create table if not exists public.district_eggs (
    id uuid primary key default gen_random_uuid(),
    district_id uuid not null unique references public.districts(id) on delete cascade,
    progress integer not null default 0 check (progress >= 0),
    threshold integer not null default 50 check (threshold > 0),
    created_at timestamptz not null default now(),
    hatched_at timestamptz
);

create table if not exists public.district_voting_sessions (
    id uuid primary key default gen_random_uuid(),
    district_id uuid not null references public.districts(id) on delete cascade,
    status text not null default 'active' check (status in ('active', 'completed', 'cancelled')),
    starts_at timestamptz not null default now(),
    ends_at timestamptz not null default (now() + interval '72 hours'),
    winner_species_id uuid references public.beast_species(id),
    created_at timestamptz not null default now()
);
create unique index if not exists voting_one_active_uidx
    on public.district_voting_sessions(district_id) where status = 'active';

create table if not exists public.species_votes (
    id uuid primary key default gen_random_uuid(),
    session_id uuid not null references public.district_voting_sessions(id) on delete cascade,
    user_id uuid not null references public.profiles(id) on delete cascade,
    species_id uuid not null references public.beast_species(id),
    created_at timestamptz not null default now(),
    unique (session_id, user_id)
);

-- ---------------------------------------------------------------------------
-- Tasks, rewards & statistics
-- ---------------------------------------------------------------------------

create table if not exists public.tasks (
    id uuid primary key default gen_random_uuid(),
    code text not null unique,
    category text not null check (category in ('physical', 'intellectual', 'creative', 'social', 'collective')),
    scope text not null check (scope in ('daily', 'weekly', 'seasonal', 'group', 'event')),
    title jsonb not null default '{}'::jsonb,
    description jsonb not null default '{}'::jsonb,
    instructions jsonb not null default '{}'::jsonb,
    verification_type text not null default 'auto' check (verification_type in ('auto', 'photo', 'moderation', 'health_connect')),
    target_value integer not null default 1 check (target_value > 0),
    unit text,
    xp_reward integer not null default 0 check (xp_reward >= 0),
    coin_reward integer not null default 0 check (coin_reward >= 0),
    icon_key text,
    min_level integer not null default 1 check (min_level >= 1),
    is_active boolean not null default true,
    starts_at timestamptz,
    ends_at timestamptz,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create index if not exists tasks_scope_idx on public.tasks(scope, is_active);
create trigger tasks_updated_at before update on public.tasks
for each row execute function public._set_updated_at();

create table if not exists public.district_tasks (
    id uuid primary key default gen_random_uuid(),
    district_id uuid not null references public.districts(id) on delete cascade,
    task_id uuid not null references public.tasks(id) on delete cascade,
    period_start date not null,
    period_end date not null,
    progress integer not null default 0 check (progress >= 0),
    target_value integer not null default 1 check (target_value > 0),
    status text not null default 'active' check (status in ('active', 'completed', 'expired')),
    created_at timestamptz not null default now(),
    completed_at timestamptz,
    unique (district_id, task_id, period_start)
);

create table if not exists public.task_submissions (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles(id) on delete cascade,
    district_id uuid not null references public.districts(id) on delete cascade,
    task_id uuid not null references public.tasks(id) on delete cascade,
    district_task_id uuid references public.district_tasks(id) on delete set null,
    status text not null default 'pending' check (status in ('pending', 'approved', 'rejected')),
    verification_type text not null default 'auto',
    proof_url text,
    proof_metadata jsonb not null default '{}'::jsonb,
    idempotency_key text,
    xp_awarded integer not null default 0,
    coins_awarded integer not null default 0,
    rejection_reason text,
    reviewed_at timestamptz,
    reviewed_by uuid references public.profiles(id),
    auto_approved boolean not null default false,
    leveled_up boolean not null default false,
    stage_up boolean not null default false,
    collective_completed boolean not null default false,
    beast_level_after integer,
    beast_stage_after text,
    created_at timestamptz not null default now()
);
create unique index if not exists submissions_idempotency_uidx
    on public.task_submissions(user_id, idempotency_key) where idempotency_key is not null;
create index if not exists submissions_user_idx on public.task_submissions(user_id, created_at desc);
create index if not exists submissions_task_idx on public.task_submissions(task_id, created_at desc);
create index if not exists submissions_status_idx on public.task_submissions(status);

create table if not exists public.task_rewards (
    id uuid primary key default gen_random_uuid(),
    task_id uuid not null references public.tasks(id) on delete cascade,
    kind text not null check (kind in ('xp', 'coins', 'item')),
    amount integer not null default 0,
    item_id uuid references public.catalog_items(id)
);

create table if not exists public.district_daily_stats (
    district_id uuid not null references public.districts(id) on delete cascade,
    stat_date date not null,
    active_users integer not null default 0,
    submissions integer not null default 0,
    approved_tasks integer not null default 0,
    xp_gained integer not null default 0,
    coins_earned integer not null default 0,
    primary key (district_id, stat_date)
);

create table if not exists public.user_contributions (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles(id) on delete cascade,
    district_id uuid not null references public.districts(id) on delete cascade,
    contrib_date date not null,
    xp integer not null default 0,
    tasks_completed integer not null default 0,
    coins integer not null default 0,
    unique (user_id, district_id, contrib_date)
);

create table if not exists public.achievements (
    id uuid primary key default gen_random_uuid(),
    code text not null unique,
    title jsonb not null default '{}'::jsonb,
    description jsonb not null default '{}'::jsonb,
    icon_key text,
    condition jsonb not null default '{}'::jsonb,
    reward_kind text,
    reward_amount integer not null default 0,
    is_active boolean not null default true,
    created_at timestamptz not null default now()
);

create table if not exists public.district_achievements (
    id uuid primary key default gen_random_uuid(),
    district_id uuid not null references public.districts(id) on delete cascade,
    achievement_id uuid not null references public.achievements(id) on delete cascade,
    unlocked_at timestamptz not null default now(),
    unique (district_id, achievement_id)
);

-- ---------------------------------------------------------------------------
-- Events & competitions
-- ---------------------------------------------------------------------------

create table if not exists public.events (
    id uuid primary key default gen_random_uuid(),
    code text not null unique,
    type text not null check (type in ('daily', 'weekly', 'monthly', 'seasonal', 'special')),
    title jsonb not null default '{}'::jsonb,
    description jsonb not null default '{}'::jsonb,
    starts_at timestamptz not null,
    ends_at timestamptz not null,
    conditions jsonb not null default '{}'::jsonb,
    goal_type text not null default 'xp',
    goal_target integer not null default 1 check (goal_target > 0),
    reward jsonb not null default '{"xp":0,"coins":0}'::jsonb,
    is_active boolean not null default true,
    created_at timestamptz not null default now()
);

create table if not exists public.event_participants (
    id uuid primary key default gen_random_uuid(),
    event_id uuid not null references public.events(id) on delete cascade,
    user_id uuid not null references public.profiles(id) on delete cascade,
    district_id uuid not null references public.districts(id) on delete cascade,
    progress integer not null default 0,
    joined_at timestamptz not null default now(),
    reward_claimed_at timestamptz,
    unique (event_id, user_id)
);

create table if not exists public.event_results (
    id uuid primary key default gen_random_uuid(),
    event_id uuid not null references public.events(id) on delete cascade,
    district_id uuid not null references public.districts(id) on delete cascade,
    rank integer not null default 0,
    score integer not null default 0,
    rewards_claimed_at timestamptz,
    unique (event_id, district_id)
);

-- ---------------------------------------------------------------------------
-- Economy: wallet, inventory, purchases
-- ---------------------------------------------------------------------------

create table if not exists public.wallet_balances (
    user_id uuid primary key references public.profiles(id) on delete cascade,
    coins integer not null default 0 check (coins >= 0),
    crystals integer not null default 0 check (crystals >= 0),
    updated_at timestamptz not null default now()
);

create table if not exists public.wallet_transactions (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles(id) on delete cascade,
    currency text not null check (currency in ('coins', 'crystals')),
    amount integer not null,
    reason text not null,
    reference_id uuid,
    balance_after integer not null,
    idempotency_key text,
    created_at timestamptz not null default now()
);
create unique index if not exists wallet_tx_idempotency_uidx
    on public.wallet_transactions(user_id, idempotency_key) where idempotency_key is not null;
create index if not exists wallet_tx_user_idx on public.wallet_transactions(user_id, created_at desc);

create table if not exists public.user_inventory (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles(id) on delete cascade,
    item_id uuid not null references public.catalog_items(id) on delete cascade,
    quantity integer not null default 1 check (quantity > 0),
    equipped boolean not null default false,
    equipped_slot text,
    source text not null default 'purchase',
    acquired_at timestamptz not null default now(),
    unique (user_id, item_id)
);

create table if not exists public.purchases (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles(id) on delete cascade,
    product_id text not null,
    store text not null default 'google_play',
    purchase_token text not null,
    order_id text,
    status text not null default 'pending' check (status in ('pending', 'verified', 'failed', 'refunded')),
    amount numeric,
    currency text,
    verified_at timestamptz,
    raw jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now(),
    unique (store, purchase_token)
);

-- ---------------------------------------------------------------------------
-- Moderation, admin, notifications, push, rate limiting
-- ---------------------------------------------------------------------------

create table if not exists public.moderation_reports (
    id uuid primary key default gen_random_uuid(),
    reporter_id uuid not null references public.profiles(id) on delete cascade,
    target_type text not null check (target_type in ('profile', 'submission', 'diary_entry', 'district')),
    target_id uuid not null,
    reason text not null,
    details text,
    status text not null default 'open' check (status in ('open', 'resolved', 'dismissed')),
    created_at timestamptz not null default now(),
    resolved_at timestamptz,
    resolved_by uuid references public.profiles(id)
);

create table if not exists public.moderation_actions (
    id uuid primary key default gen_random_uuid(),
    moderator_id uuid not null references public.profiles(id),
    report_id uuid references public.moderation_reports(id) on delete set null,
    action text not null,
    target_type text,
    target_id uuid,
    notes text,
    created_at timestamptz not null default now()
);

create table if not exists public.audit_logs (
    id uuid primary key default gen_random_uuid(),
    admin_id uuid references public.profiles(id),
    action text not null,
    entity_type text,
    entity_id uuid,
    details jsonb not null default '{}'::jsonb,
    created_at timestamptz not null default now()
);

create table if not exists public.action_rate_limits (
    user_id uuid not null references public.profiles(id) on delete cascade,
    action text not null,
    window_start timestamptz not null,
    count integer not null default 0,
    primary key (user_id, action, window_start)
);

create table if not exists public.push_tokens (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles(id) on delete cascade,
    token text not null unique,
    platform text not null default 'android',
    updated_at timestamptz not null default now()
);

create table if not exists public.notifications (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles(id) on delete cascade,
    kind text not null,
    title jsonb not null default '{}'::jsonb,
    body jsonb not null default '{}'::jsonb,
    payload jsonb not null default '{}'::jsonb,
    read_at timestamptz,
    created_at timestamptz not null default now()
);
create index if not exists notifications_user_idx on public.notifications(user_id, created_at desc);

-- ---------------------------------------------------------------------------
-- New auth user provisioning
-- ---------------------------------------------------------------------------

create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_username text;
    v_display text;
begin
    v_username := 'user_' || substr(replace(new.id::text, '-', ''), 1, 8);
    v_display := coalesce(
        nullif(trim(new.raw_user_meta_data ->> 'display_name'), ''),
        nullif(split_part(coalesce(new.email, ''), '@', 1), ''),
        'resident'
    );

    insert into public.profiles (id, username, display_name)
    values (new.id, v_username, left(v_display, 40))
    on conflict (id) do nothing;

    insert into public.user_settings (user_id)
    values (new.id)
    on conflict (user_id) do nothing;

    insert into public.wallet_balances (user_id, coins, crystals)
    values (new.id, 0, 0)
    on conflict (user_id) do nothing;

    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
after insert on auth.users
for each row execute function public.handle_new_user();
