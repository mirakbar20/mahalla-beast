-- Mahalla Beast — push token RPCs and notification delivery marker

alter table public.notifications
    add column if not exists push_sent_at timestamptz;

create index if not exists notifications_pending_push_idx
    on public.notifications (created_at)
    where push_sent_at is null;

create or replace function public.register_push_token(
    p_token text,
    p_platform text default 'android'
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_token text := btrim(coalesce(p_token, ''));
    v_platform text := lower(btrim(coalesce(p_platform, 'android')));
    v_id uuid;
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;
    if length(v_token) < 10 or length(v_token) > 4096 then
        raise exception 'invalid push token' using errcode = 'P0001';
    end if;
    if v_platform not in ('android', 'ios', 'web') then
        v_platform := 'android';
    end if;

    insert into public.push_tokens (user_id, token, platform, updated_at)
    values (v_uid, v_token, v_platform, now())
    on conflict (token) do update set
        user_id = excluded.user_id,
        platform = excluded.platform,
        updated_at = now()
    returning id into v_id;

    return jsonb_build_object('ok', true, 'token_id', v_id);
end;
$$;

create or replace function public.unregister_push_token(p_token text)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
begin
    if v_uid is null then
        raise exception 'not authenticated' using errcode = '28000';
    end if;

    delete from public.push_tokens
    where user_id = v_uid and token = btrim(coalesce(p_token, ''));

    return jsonb_build_object('ok', true);
end;
$$;

revoke execute on function public.register_push_token(text, text) from public, anon;
revoke execute on function public.unregister_push_token(text) from public, anon;

grant execute on function public.register_push_token(text, text) to authenticated;
grant execute on function public.unregister_push_token(text) to authenticated;
