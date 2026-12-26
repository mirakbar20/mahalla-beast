-- Mahalla Beast — close internal functions to API clients and fix purchase crediting
--
-- Hosted Supabase may grant EXECUTE on new functions in public directly to anon and authenticated (default
-- privileges). Revoking from PUBLIC does not remove such a grant, so signed-in users could call helpers like
-- _add_wallet through /rest/v1/rpc. The helpers are only meant to run inside SECURITY DEFINER RPCs and triggers.

do $$
declare
    f regprocedure;
begin
    for f in
        select p.oid::regprocedure
        from pg_proc p
        join pg_namespace n on n.oid = p.pronamespace
        where n.nspname = 'public'
          and (p.proname like '\_%' or p.proname = 'handle_new_user')
    loop
        execute format('revoke execute on function %s from public, anon, authenticated', f);
        execute format('grant execute on function %s to service_role', f);
    end loop;
end;
$$;

-- Functions added later must be granted to clients explicitly.
alter default privileges in schema public revoke execute on functions from anon, authenticated;

-- ---------------------------------------------------------------------------
-- _credit_purchase: PostgREST passes the claims as JSON in request.jwt.claims. The old check read only the legacy
-- request.jwt.claim.role setting and therefore refused the service role.
-- ---------------------------------------------------------------------------

create or replace function public._credit_purchase(
    p_user_id uuid,
    p_product_id text,
    p_crystals integer,
    p_purchase_token text,
    p_order_id text default null,
    p_raw jsonb default '{}'::jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_role text := coalesce(
        nullif(current_setting('request.jwt.claim.role', true), ''),
        nullif(current_setting('request.jwt.claims', true), '')::jsonb ->> 'role',
        ''
    );
    p public.purchases;
begin
    if v_role <> 'service_role' then
        raise exception 'forbidden' using errcode = '42501';
    end if;
    if p_user_id is null or p_product_id is null or nullif(btrim(coalesce(p_purchase_token, '')), '') is null then
        raise exception 'invalid purchase data' using errcode = 'P0001';
    end if;
    if coalesce(p_crystals, 0) <= 0 or p_crystals > 100000 then
        raise exception 'invalid crystals amount' using errcode = 'P0001';
    end if;
    if not exists (select 1 from public.profiles where id = p_user_id) then
        raise exception 'user not found' using errcode = 'P0001';
    end if;

    -- Creates or locks the row of this token, so concurrent calls for the same purchase run one after another.
    insert into public.purchases (user_id, product_id, store, purchase_token, order_id, status, raw)
    values (p_user_id, p_product_id, 'google_play', p_purchase_token, p_order_id, 'pending', coalesce(p_raw, '{}'::jsonb))
    on conflict (store, purchase_token) do nothing;

    select * into p
    from public.purchases
    where store = 'google_play' and purchase_token = p_purchase_token
    for update;

    if p.user_id <> p_user_id then
        raise exception 'purchase token already used' using errcode = 'P0001';
    end if;
    if p.status = 'verified' then
        return jsonb_build_object('status', 'already_verified', 'wallet', public._wallet_json(p_user_id));
    end if;

    update public.purchases
    set status = 'verified',
        verified_at = now(),
        raw = coalesce(p_raw, '{}'::jsonb),
        order_id = coalesce(p_order_id, order_id)
    where id = p.id;

    perform public._add_wallet(
        p_user_id, 'crystals', p_crystals, 'google_play_purchase', null,
        'google-play-' || p_purchase_token
    );

    return jsonb_build_object('status', 'verified', 'wallet', public._wallet_json(p_user_id));
end;
$$;

revoke execute on function public._credit_purchase(uuid, text, integer, text, text, jsonb) from public, anon, authenticated;
grant execute on function public._credit_purchase(uuid, text, integer, text, text, jsonb) to service_role;
