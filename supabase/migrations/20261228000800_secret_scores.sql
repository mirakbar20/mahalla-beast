-- Cities compete, so nobody sees the points of another city: not in a ranking, not on its page, not through the API.
-- Residents see their own city, moderators see everything. Level, beast, achievements and diary stay open to guests.

create or replace function public.sees_score(p_district uuid)
returns boolean
language sql
stable
security definer
set search_path = public, pg_temp
as $$
    select coalesce(p_district = public.current_district_id(), false) or public.is_moderator();
$$;
grant execute on function public.sees_score(uuid) to authenticated, service_role;
revoke execute on function public.sees_score(uuid) from public, anon;

-- 1. What functions answer. Zero means "not told"; the app does not draw it.
do $$
declare
    change record;
    body text;
begin
    for change in
        select * from (values
            ('public._district_json(public.districts)', '''total_xp'', p.total_xp,', '''total_xp'', case when public.sees_score(p.id) then p.total_xp else 0 end,'),
            ('public._beast_json(public.beasts)', '''xp'', p.xp,', '''xp'', case when public.sees_score(p.district_id) then p.xp else 0 end,'),
            ('public._event_json(public.events, uuid)', '''district_score'', v_district_score,', '''district_score'', case when public.sees_score(p_district) then v_district_score else 0 end,'),
            -- The hundred best are those of my own city: their points added up would give the points of another one.
            ('public.get_rankings(text, text, integer, integer, uuid, text)', 'v_my_district := public.current_district_id();',
             E'v_my_district := public.current_district_id();\n    if not public.sees_score(p_district_id) then\n        p_district_id := null;\n    end if;'),
            ('public.get_rankings(text, text, integer, integer, uuid, text)', '''score'', x.score, ''level'', x.level' || E'\n', '''score'', case when public.sees_score(x.id) then x.score else 0 end, ''level'', x.level' || E'\n'),
            ('public.get_home_dashboard(uuid)', 'where id = p_district_id and deleted_at is null;', 'where id = p_district_id and deleted_at is null and public.sees_score(id);')
        ) as v(func, old_text, new_text)
    loop
        body := pg_get_functiondef(change.func::regprocedure);
        continue when position(change.new_text in body) > 0;
        if position(change.old_text in body) = 0 then
            raise exception '% has changed: "%" is not there', change.func, change.old_text;
        end if;
        execute replace(body, change.old_text, change.new_text);
    end loop;
end
$$;

-- 2. What can be read from the tables directly.
drop policy if exists districts_select on public.districts;
create policy districts_select on public.districts
    for select to authenticated using (deleted_at is null and is_active and public.sees_score(id));

drop policy if exists beasts_select on public.beasts;
create policy beasts_select on public.beasts
    for select to authenticated using (public.sees_score(district_id));

drop policy if exists district_daily_stats_select on public.district_daily_stats;
create policy district_daily_stats_select on public.district_daily_stats
    for select to authenticated using (public.sees_score(district_id));

drop policy if exists district_tasks_select on public.district_tasks;
create policy district_tasks_select on public.district_tasks
    for select to authenticated using (public.sees_score(district_id));

drop policy if exists event_results_select on public.event_results;
create policy event_results_select on public.event_results
    for select to authenticated using (public.sees_score(district_id));

drop policy if exists beast_events_select on public.beast_events;
create policy beast_events_select on public.beast_events
    for select to authenticated using (exists (
        select 1 from public.beasts b where b.id = beast_id and public.sees_score(b.district_id)
    ));

-- 3. The place picker asked the table itself; now it asks for one city and gets it without points.
create or replace function public.get_city_place(p_city_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    d public.districts;
begin
    if auth.uid() is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    select x.* into d
    from public.districts x
    join public.cities c on c.id = x.city_id and c.is_active
    where x.city_id = p_city_id and x.is_active and x.deleted_at is null
    order by x.total_xp desc, x.id
    limit 1;
    if d.id is null then
        raise exception 'district not found' using errcode = 'P0001';
    end if;
    return public._district_json(d);
end;
$$;
revoke execute on function public.get_city_place(uuid) from public, anon;
grant execute on function public.get_city_place(uuid) to authenticated, service_role;
