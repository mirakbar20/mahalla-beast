-- "New tasks" and "The event has started". An hourly job looks for what residents have not been told about yet and puts one
-- message for each of them into the queue which send-push-notifications sends out.
--
-- Not to be a nuisance: only in the daytime (09:00 to 21:00 in Tashkent), all new tasks in one message, and no more than
-- one message about tasks a day. Whoever switched a kind of message off does not get it at all.

alter table public.tasks add column if not exists announced_at timestamptz;
alter table public.events add column if not exists announced_at timestamptz;

-- Nobody should hear today about what has been there for a long time.
update public.tasks set announced_at = now() where announced_at is null;
update public.events set announced_at = now() where announced_at is null and starts_at <= now();

create or replace function public._announce_news(p_now timestamptz default now())
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_hour integer := extract(hour from p_now at time zone 'Asia/Tashkent');
    v_tasks jsonb;
    v_count integer := 0;
    v_event public.events;
    v_events integer := 0;
    v_told integer := 0;
    v_rows integer;
begin
    if v_hour < 9 or v_hour >= 21 then
        return jsonb_build_object('tasks', 0, 'events', 0, 'notifications', 0);
    end if;
    perform pg_advisory_xact_lock(hashtext('mahalla.announce'));

    if not exists (select 1 from public.notifications where kind = 'task_new' and created_at > p_now - interval '20 hours') then
        with fresh as (
            update public.tasks set announced_at = p_now
            where announced_at is null and is_active and scope <> 'event'
              and (starts_at is null or starts_at <= p_now)
              and (ends_at is null or ends_at > p_now)
            returning title, xp_reward
        )
        select count(*), (array_agg(title order by xp_reward desc))[1] into v_count, v_tasks from fresh;

        if v_count > 0 then
            insert into public.notifications (user_id, kind, title, body, payload)
            select m.user_id, 'task_new',
                jsonb_build_object('ru', 'Новые задания', 'uz', 'Yangi topshiriqlar', 'en', 'New tasks'),
                case when v_count = 1 then v_tasks else jsonb_build_object(
                    'ru', coalesce(v_tasks ->> 'ru', '') || ' и ещё ' || (v_count - 1),
                    'uz', coalesce(v_tasks ->> 'uz', '') || ' va yana ' || (v_count - 1) || ' ta',
                    'en', coalesce(v_tasks ->> 'en', '') || ' and ' || (v_count - 1) || ' more'
                ) end,
                jsonb_build_object('count', v_count)
            from public.district_members m
            join public.profiles p on p.id = m.user_id and p.deleted_at is null
            left join public.user_settings s on s.user_id = m.user_id
            where m.left_at is null
              and coalesce((s.notifications ->> 'enabled')::boolean, true)
              and coalesce((s.notifications ->> 'tasks')::boolean, true);
            get diagnostics v_told = row_count;
        end if;
    end if;

    for v_event in
        update public.events set announced_at = p_now
        where announced_at is null and is_active and starts_at <= p_now and ends_at > p_now
        returning *
    loop
        insert into public.notifications (user_id, kind, title, body, payload)
        select m.user_id, 'event_start',
            jsonb_build_object('ru', 'Событие началось', 'uz', 'Tadbir boshlandi', 'en', 'The event has started'),
            v_event.title,
            jsonb_build_object('event_id', v_event.id, 'event_code', v_event.code)
        from public.district_members m
        join public.profiles p on p.id = m.user_id and p.deleted_at is null
        left join public.user_settings s on s.user_id = m.user_id
        where m.left_at is null
          and coalesce((s.notifications ->> 'enabled')::boolean, true)
          and coalesce((s.notifications ->> 'events')::boolean, true);
        get diagnostics v_rows = row_count;
        v_events := v_events + 1;
        v_told := v_told + v_rows;
    end loop;

    return jsonb_build_object('tasks', v_count, 'events', v_events, 'notifications', v_told);
end;
$$;

revoke execute on function public._announce_news(timestamptz) from public, anon, authenticated;
grant execute on function public._announce_news(timestamptz) to service_role;

-- Both jobs run inside the database, so they need neither an Edge Function nor a secret. A database without pg_cron (the
-- tests) is left without them.
do $$
begin
    if exists (select 1 from pg_extension where extname = 'pg_cron') then
        perform cron.schedule('mahalla-announce', '5 * * * *', 'select public._announce_news()');
        perform cron.schedule('mahalla-leagues', '2 * * * *', 'select public._close_league_weeks()');
    end if;
end;
$$;
