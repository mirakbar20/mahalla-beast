-- Mahalla Beast — helper functions, RLS policies and grants
-- All game mutations go through SECURITY DEFINER RPCs (see 0003_game_functions.sql).

-- ---------------------------------------------------------------------------
-- Helpers
-- ---------------------------------------------------------------------------

create or replace function public.current_district_id()
returns uuid
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    select district_id from public.profiles where id = auth.uid();
$$;

create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    select exists (
        select 1 from public.profiles where id = auth.uid() and role = 'admin' and deleted_at is null
    );
$$;

create or replace function public.is_moderator()
returns boolean
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    select exists (
        select 1 from public.profiles
        where id = auth.uid() and role in ('moderator', 'admin') and deleted_at is null
    );
$$;

create or replace function public.current_user_language()
returns text
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    select coalesce((select language from public.user_settings where user_id = auth.uid()), 'ru');
$$;

-- ---------------------------------------------------------------------------
-- Enable RLS on every public table
-- ---------------------------------------------------------------------------

do $$
declare
    t text;
begin
    for t in
        select tablename from pg_tables where schemaname = 'public'
    loop
        execute format('alter table public.%I enable row level security', t);
    end loop;
end;
$$;

-- ---------------------------------------------------------------------------
-- Read-only catalogs
-- ---------------------------------------------------------------------------

drop policy if exists countries_select on public.countries;
create policy countries_select on public.countries
    for select to authenticated using (is_active);
drop policy if exists countries_admin on public.countries;
create policy countries_admin on public.countries
    for all to authenticated using (public.is_admin()) with check (public.is_admin());

drop policy if exists cities_select on public.cities;
create policy cities_select on public.cities
    for select to authenticated using (is_active);
drop policy if exists cities_admin on public.cities;
create policy cities_admin on public.cities
    for all to authenticated using (public.is_admin()) with check (public.is_admin());

drop policy if exists districts_select on public.districts;
create policy districts_select on public.districts
    for select to authenticated using (deleted_at is null and is_active);
drop policy if exists districts_admin on public.districts;
create policy districts_admin on public.districts
    for all to authenticated using (public.is_admin()) with check (public.is_admin());

-- ---------------------------------------------------------------------------
-- Profiles & settings
-- ---------------------------------------------------------------------------

drop policy if exists profiles_select on public.profiles;
create policy profiles_select on public.profiles
    for select to authenticated
    using (
        id = auth.uid()
        or public.is_moderator()
        or (is_profile_public and deleted_at is null and district_id = public.current_district_id())
    );
-- No INSERT/UPDATE/DELETE policies: writes only via RPCs (trigger creates the row).

drop policy if exists user_settings_select on public.user_settings;
create policy user_settings_select on public.user_settings
    for select to authenticated using (user_id = auth.uid());
drop policy if exists user_settings_update on public.user_settings;
create policy user_settings_update on public.user_settings
    for update to authenticated using (user_id = auth.uid()) with check (user_id = auth.uid());

drop policy if exists district_members_select on public.district_members;
create policy district_members_select on public.district_members
    for select to authenticated
    using (
        user_id = auth.uid()
        or district_id = public.current_district_id()
        or public.is_moderator()
    );

-- ---------------------------------------------------------------------------
-- Game state (readable, writes via RPC only)
-- ---------------------------------------------------------------------------

drop policy if exists beast_species_select on public.beast_species;
create policy beast_species_select on public.beast_species
    for select to authenticated using (is_active);
drop policy if exists beast_species_admin on public.beast_species;
create policy beast_species_admin on public.beast_species
    for all to authenticated using (public.is_admin()) with check (public.is_admin());

drop policy if exists beasts_select on public.beasts;
create policy beasts_select on public.beasts
    for select to authenticated using (true);

drop policy if exists beast_dna_select on public.beast_dna;
create policy beast_dna_select on public.beast_dna
    for select to authenticated using (true);

drop policy if exists beast_items_select on public.beast_items;
create policy beast_items_select on public.beast_items
    for select to authenticated using (true);

drop policy if exists beast_events_select on public.beast_events;
create policy beast_events_select on public.beast_events
    for select to authenticated using (true);

drop policy if exists beast_diary_select on public.beast_diary_entries;
create policy beast_diary_select on public.beast_diary_entries
    for select to authenticated using (true);

drop policy if exists district_eggs_select on public.district_eggs;
create policy district_eggs_select on public.district_eggs
    for select to authenticated using (true);

drop policy if exists voting_sessions_select on public.district_voting_sessions;
create policy voting_sessions_select on public.district_voting_sessions
    for select to authenticated using (true);

drop policy if exists species_votes_select on public.species_votes;
create policy species_votes_select on public.species_votes
    for select to authenticated using (user_id = auth.uid() or public.is_moderator());

-- ---------------------------------------------------------------------------
-- Tasks & statistics
-- ---------------------------------------------------------------------------

drop policy if exists tasks_select on public.tasks;
create policy tasks_select on public.tasks
    for select to authenticated using (is_active);
drop policy if exists tasks_admin on public.tasks;
create policy tasks_admin on public.tasks
    for all to authenticated using (public.is_admin()) with check (public.is_admin());

drop policy if exists district_tasks_select on public.district_tasks;
create policy district_tasks_select on public.district_tasks
    for select to authenticated using (true);

drop policy if exists task_submissions_select on public.task_submissions;
create policy task_submissions_select on public.task_submissions
    for select to authenticated using (user_id = auth.uid() or public.is_moderator());

drop policy if exists task_rewards_select on public.task_rewards;
create policy task_rewards_select on public.task_rewards
    for select to authenticated using (true);
drop policy if exists task_rewards_admin on public.task_rewards;
create policy task_rewards_admin on public.task_rewards
    for all to authenticated using (public.is_admin()) with check (public.is_admin());

drop policy if exists district_daily_stats_select on public.district_daily_stats;
create policy district_daily_stats_select on public.district_daily_stats
    for select to authenticated using (true);

drop policy if exists user_contributions_select on public.user_contributions;
create policy user_contributions_select on public.user_contributions
    for select to authenticated using (user_id = auth.uid() or public.is_moderator());

drop policy if exists achievements_select on public.achievements;
create policy achievements_select on public.achievements
    for select to authenticated using (is_active);
drop policy if exists achievements_admin on public.achievements;
create policy achievements_admin on public.achievements
    for all to authenticated using (public.is_admin()) with check (public.is_admin());

drop policy if exists district_achievements_select on public.district_achievements;
create policy district_achievements_select on public.district_achievements
    for select to authenticated using (true);

-- ---------------------------------------------------------------------------
-- Events
-- ---------------------------------------------------------------------------

drop policy if exists events_select on public.events;
create policy events_select on public.events
    for select to authenticated using (is_active);
drop policy if exists events_admin on public.events;
create policy events_admin on public.events
    for all to authenticated using (public.is_admin()) with check (public.is_admin());

drop policy if exists event_participants_select on public.event_participants;
create policy event_participants_select on public.event_participants
    for select to authenticated using (user_id = auth.uid() or public.is_moderator());

drop policy if exists event_results_select on public.event_results;
create policy event_results_select on public.event_results
    for select to authenticated using (true);

-- ---------------------------------------------------------------------------
-- Economy
-- ---------------------------------------------------------------------------

drop policy if exists catalog_items_select on public.catalog_items;
create policy catalog_items_select on public.catalog_items
    for select to authenticated using (is_active);
drop policy if exists catalog_items_admin on public.catalog_items;
create policy catalog_items_admin on public.catalog_items
    for all to authenticated using (public.is_admin()) with check (public.is_admin());

drop policy if exists user_inventory_select on public.user_inventory;
create policy user_inventory_select on public.user_inventory
    for select to authenticated using (user_id = auth.uid());

drop policy if exists wallet_balances_select on public.wallet_balances;
create policy wallet_balances_select on public.wallet_balances
    for select to authenticated using (user_id = auth.uid());

drop policy if exists wallet_transactions_select on public.wallet_transactions;
create policy wallet_transactions_select on public.wallet_transactions
    for select to authenticated using (user_id = auth.uid());

drop policy if exists purchases_select on public.purchases;
create policy purchases_select on public.purchases
    for select to authenticated using (user_id = auth.uid());

-- ---------------------------------------------------------------------------
-- Moderation, admin, notifications
-- ---------------------------------------------------------------------------

drop policy if exists moderation_reports_select on public.moderation_reports;
create policy moderation_reports_select on public.moderation_reports
    for select to authenticated using (reporter_id = auth.uid() or public.is_moderator());

drop policy if exists moderation_actions_select on public.moderation_actions;
create policy moderation_actions_select on public.moderation_actions
    for select to authenticated using (public.is_moderator());

drop policy if exists audit_logs_select on public.audit_logs;
create policy audit_logs_select on public.audit_logs
    for select to authenticated using (public.is_admin());

drop policy if exists push_tokens_own on public.push_tokens;
create policy push_tokens_own on public.push_tokens
    for all to authenticated using (user_id = auth.uid()) with check (user_id = auth.uid());

drop policy if exists notifications_select on public.notifications;
create policy notifications_select on public.notifications
    for select to authenticated using (user_id = auth.uid());
drop policy if exists notifications_update on public.notifications;
create policy notifications_update on public.notifications
    for update to authenticated using (user_id = auth.uid()) with check (user_id = auth.uid());

-- action_rate_limits: RLS enabled, no policies => RPC-only access.

-- ---------------------------------------------------------------------------
-- Privileges
-- ---------------------------------------------------------------------------

revoke all on all tables in schema public from anon, authenticated;

grant select on
    public.countries,
    public.cities,
    public.districts,
    public.profiles,
    public.user_settings,
    public.district_members,
    public.beast_species,
    public.beasts,
    public.beast_dna,
    public.beast_items,
    public.beast_events,
    public.beast_diary_entries,
    public.district_eggs,
    public.district_voting_sessions,
    public.species_votes,
    public.tasks,
    public.district_tasks,
    public.task_submissions,
    public.task_rewards,
    public.district_daily_stats,
    public.user_contributions,
    public.achievements,
    public.district_achievements,
    public.events,
    public.event_participants,
    public.event_results,
    public.catalog_items,
    public.user_inventory,
    public.wallet_balances,
    public.wallet_transactions,
    public.purchases,
    public.moderation_reports,
    public.moderation_actions,
    public.audit_logs,
    public.push_tokens,
    public.notifications
to authenticated;

grant update on public.user_settings, public.notifications to authenticated;
grant insert, update, delete on public.push_tokens to authenticated;

revoke execute on all functions in schema public from public, anon;

grant execute on function
    public.current_district_id(),
    public.is_admin(),
    public.is_moderator(),
    public.current_user_language()
to authenticated;
