-- Mahalla Beast — moderation, admin RPCs and purchase verification helper

create or replace function public._audit(
    p_admin uuid,
    p_action text,
    p_entity_type text,
    p_entity_id uuid,
    p_details jsonb default '{}'::jsonb
)
returns void
language sql
security definer
set search_path = public, pg_temp
as $$
    insert into public.audit_logs (admin_id, action, entity_type, entity_id, details)
    values (p_admin, p_action, p_entity_type, p_entity_id, coalesce(p_details, '{}'::jsonb));
$$;

-- ---------------------------------------------------------------------------
-- Moderation
-- ---------------------------------------------------------------------------

create or replace function public.review_submission(
    p_submission_id uuid,
    p_decision text,
    p_reason text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    s public.task_submissions;
    v_result jsonb;
    v_reason text := nullif(btrim(coalesce(p_reason, '')), '');
    v_decision text := lower(coalesce(p_decision, ''));
begin
    if v_uid is null or not public.is_moderator() then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    select * into s from public.task_submissions where id = p_submission_id for update;
    if s.id is null then
        raise exception 'submission not found' using errcode = 'P0001';
    end if;
    if s.status <> 'pending' then
        raise exception 'submission already reviewed' using errcode = 'P0001';
    end if;

    if v_decision in ('approve', 'approved') then
        update public.task_submissions set reviewed_by = v_uid where id = s.id;
        v_result := public._apply_task_rewards(s.id);
        perform public._audit(v_uid, 'submission.approve', 'task_submission', s.id, jsonb_build_object('result', v_result));
        perform public._enqueue_notification(
            s.user_id, 'submission_approved',
            public._localized('Задание подтверждено', 'Vazifa tasdiqlandi', 'Submission approved'),
            public._localized('Награды за задание начислены.', 'Vazifa uchun mukofotlar qo‘shildi.', 'Your task rewards have been credited.'),
            jsonb_build_object('submission_id', s.id)
        );
    elsif v_decision in ('reject', 'rejected') then
        update public.task_submissions
        set status = 'rejected',
            rejection_reason = coalesce(v_reason, 'rejected'),
            reviewed_at = now(),
            reviewed_by = v_uid
        where id = s.id;
        perform public._audit(v_uid, 'submission.reject', 'task_submission', s.id, jsonb_build_object('reason', v_reason));
        perform public._enqueue_notification(
            s.user_id, 'submission_rejected',
            public._localized('Задание отклонено', 'Vazifa rad etildi', 'Submission rejected'),
            public._localized('Проверьте причину и попробуйте снова.', 'Sababni ko‘rib chiqib, qayta urinib ko‘ring.', 'Check the reason and try again.'),
            jsonb_build_object('submission_id', s.id)
        );
    else
        raise exception 'invalid decision' using errcode = 'P0001';
    end if;

    return public._submission_result_json(s.id);
end;
$$;

create or replace function public.admin_resolve_report(
    p_report_id uuid,
    p_status text,
    p_action text default 'reviewed',
    p_notes text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    r public.moderation_reports;
begin
    if v_uid is null or not public.is_moderator() then
        raise exception 'forbidden' using errcode = '42501';
    end if;
    if p_status not in ('resolved', 'dismissed') then
        raise exception 'invalid status' using errcode = 'P0001';
    end if;

    select * into r from public.moderation_reports where id = p_report_id for update;
    if r.id is null then
        raise exception 'report not found' using errcode = 'P0001';
    end if;

    update public.moderation_reports
    set status = p_status, resolved_at = now(), resolved_by = v_uid
    where id = p_report_id;

    insert into public.moderation_actions (moderator_id, report_id, action, target_type, target_id, notes)
    values (v_uid, r.id, coalesce(p_action, 'reviewed'), r.target_type, r.target_id, p_notes);

    perform public._audit(v_uid, 'report.' || p_status, 'moderation_report', r.id, jsonb_build_object('notes', p_notes));

    return jsonb_build_object('report_id', r.id, 'status', p_status);
end;
$$;

-- ---------------------------------------------------------------------------
-- Admin upserts
-- ---------------------------------------------------------------------------

create or replace function public.admin_upsert_district(
    p_id uuid default null,
    p_city_id uuid default null,
    p_slug text default null,
    p_names jsonb default null,
    p_description jsonb default null,
    p_egg_threshold integer default null,
    p_is_active boolean default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_id uuid;
    d public.districts;
begin
    if v_uid is null or not public.is_admin() then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    if p_id is null then
        if p_city_id is null or p_slug is null or p_names is null then
            raise exception 'city, slug and names are required' using errcode = 'P0001';
        end if;
        insert into public.districts (city_id, slug, names, description, egg_threshold, is_active)
        values (p_city_id, p_slug, p_names, coalesce(p_description, '{}'::jsonb), coalesce(p_egg_threshold, 50), coalesce(p_is_active, true))
        returning id into v_id;
    else
        v_id := p_id;
        update public.districts
        set city_id = coalesce(p_city_id, city_id),
            slug = coalesce(p_slug, slug),
            names = coalesce(p_names, names),
            description = coalesce(p_description, description),
            egg_threshold = coalesce(p_egg_threshold, egg_threshold),
            is_active = coalesce(p_is_active, is_active)
        where id = v_id;
        if not found then
            raise exception 'district not found' using errcode = 'P0001';
        end if;
    end if;

    select * into d from public.districts where id = v_id;
    perform public._audit(v_uid, 'district.upsert', 'district', v_id, jsonb_build_object('slug', d.slug));
    return public._district_json(d);
end;
$$;

create or replace function public.admin_upsert_species(
    p_id uuid default null,
    p_code text default null,
    p_names jsonb default null,
    p_descriptions jsonb default null,
    p_rarity text default null,
    p_palette jsonb default null,
    p_traits jsonb default null,
    p_is_active boolean default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_id uuid;
    s public.beast_species;
begin
    if v_uid is null or not public.is_admin() then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    if p_id is null then
        if p_code is null or p_names is null then
            raise exception 'code and names are required' using errcode = 'P0001';
        end if;
        insert into public.beast_species (code, names, descriptions, rarity, palette, traits, is_active)
        values (
            p_code, p_names, coalesce(p_descriptions, '{}'::jsonb), coalesce(p_rarity, 'common'),
            coalesce(p_palette, '{}'::jsonb), coalesce(p_traits, '{}'::jsonb), coalesce(p_is_active, true)
        )
        returning id into v_id;
    else
        v_id := p_id;
        update public.beast_species
        set code = coalesce(p_code, code),
            names = coalesce(p_names, names),
            descriptions = coalesce(p_descriptions, descriptions),
            rarity = coalesce(p_rarity, rarity),
            palette = coalesce(p_palette, palette),
            traits = coalesce(p_traits, traits),
            is_active = coalesce(p_is_active, is_active)
        where id = v_id;
        if not found then
            raise exception 'species not found' using errcode = 'P0001';
        end if;
    end if;

    select * into s from public.beast_species where id = v_id;
    perform public._audit(v_uid, 'species.upsert', 'beast_species', v_id, jsonb_build_object('code', s.code));
    return public._species_json(s);
end;
$$;

create or replace function public.admin_upsert_task(
    p_id uuid default null,
    p_code text default null,
    p_category text default null,
    p_scope text default null,
    p_title jsonb default null,
    p_description jsonb default null,
    p_instructions jsonb default null,
    p_verification_type text default null,
    p_target_value integer default null,
    p_unit text default null,
    p_xp_reward integer default null,
    p_coin_reward integer default null,
    p_icon_key text default null,
    p_min_level integer default null,
    p_is_active boolean default null,
    p_starts_at timestamptz default null,
    p_ends_at timestamptz default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_id uuid;
    t public.tasks;
begin
    if v_uid is null or not public.is_admin() then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    if p_id is null then
        if p_code is null or p_category is null or p_scope is null or p_title is null then
            raise exception 'code, category, scope and title are required' using errcode = 'P0001';
        end if;
        insert into public.tasks (
            code, category, scope, title, description, instructions, verification_type,
            target_value, unit, xp_reward, coin_reward, icon_key, min_level, is_active, starts_at, ends_at
        )
        values (
            p_code, p_category, p_scope, p_title, coalesce(p_description, '{}'::jsonb), coalesce(p_instructions, '{}'::jsonb),
            coalesce(p_verification_type, 'auto'), coalesce(p_target_value, 1), p_unit,
            coalesce(p_xp_reward, 0), coalesce(p_coin_reward, 0), p_icon_key,
            coalesce(p_min_level, 1), coalesce(p_is_active, true), p_starts_at, p_ends_at
        )
        returning id into v_id;
    else
        v_id := p_id;
        update public.tasks
        set code = coalesce(p_code, code),
            category = coalesce(p_category, category),
            scope = coalesce(p_scope, scope),
            title = coalesce(p_title, title),
            description = coalesce(p_description, description),
            instructions = coalesce(p_instructions, instructions),
            verification_type = coalesce(p_verification_type, verification_type),
            target_value = coalesce(p_target_value, target_value),
            unit = coalesce(p_unit, unit),
            xp_reward = coalesce(p_xp_reward, xp_reward),
            coin_reward = coalesce(p_coin_reward, coin_reward),
            icon_key = coalesce(p_icon_key, icon_key),
            min_level = coalesce(p_min_level, min_level),
            is_active = coalesce(p_is_active, is_active),
            starts_at = coalesce(p_starts_at, starts_at),
            ends_at = coalesce(p_ends_at, ends_at)
        where id = v_id;
        if not found then
            raise exception 'task not found' using errcode = 'P0001';
        end if;
    end if;

    select * into t from public.tasks where id = v_id;
    perform public._audit(v_uid, 'task.upsert', 'task', v_id, jsonb_build_object('code', t.code));
    return public._task_json(t, v_uid, null, 1);
end;
$$;

create or replace function public.admin_upsert_event(
    p_id uuid default null,
    p_code text default null,
    p_type text default null,
    p_title jsonb default null,
    p_description jsonb default null,
    p_starts_at timestamptz default null,
    p_ends_at timestamptz default null,
    p_goal_type text default null,
    p_goal_target integer default null,
    p_reward jsonb default null,
    p_conditions jsonb default null,
    p_is_active boolean default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_id uuid;
    e public.events;
    v_district uuid;
begin
    if v_uid is null or not public.is_admin() then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    if p_id is null then
        if p_code is null or p_type is null or p_title is null or p_starts_at is null or p_ends_at is null then
            raise exception 'code, type, title, starts_at and ends_at are required' using errcode = 'P0001';
        end if;
        insert into public.events (code, type, title, description, starts_at, ends_at, goal_type, goal_target, reward, conditions, is_active)
        values (
            p_code, p_type, p_title, coalesce(p_description, '{}'::jsonb), p_starts_at, p_ends_at,
            coalesce(p_goal_type, 'xp'), coalesce(p_goal_target, 1),
            coalesce(p_reward, '{"xp":0,"coins":0}'::jsonb), coalesce(p_conditions, '{}'::jsonb), coalesce(p_is_active, true)
        )
        returning id into v_id;
    else
        v_id := p_id;
        update public.events
        set code = coalesce(p_code, code),
            type = coalesce(p_type, type),
            title = coalesce(p_title, title),
            description = coalesce(p_description, description),
            starts_at = coalesce(p_starts_at, starts_at),
            ends_at = coalesce(p_ends_at, ends_at),
            goal_type = coalesce(p_goal_type, goal_type),
            goal_target = coalesce(p_goal_target, goal_target),
            reward = coalesce(p_reward, reward),
            conditions = coalesce(p_conditions, conditions),
            is_active = coalesce(p_is_active, is_active)
        where id = v_id;
        if not found then
            raise exception 'event not found' using errcode = 'P0001';
        end if;
    end if;

    select * into e from public.events where id = v_id;
    v_district := public.current_district_id();
    perform public._audit(v_uid, 'event.upsert', 'event', v_id, jsonb_build_object('code', e.code));
    return public._event_json(e, v_district);
end;
$$;

create or replace function public.admin_upsert_catalog_item(
    p_id uuid default null,
    p_code text default null,
    p_category text default null,
    p_rarity text default null,
    p_name jsonb default null,
    p_description jsonb default null,
    p_currency text default null,
    p_price integer default null,
    p_preview_key text default null,
    p_metadata jsonb default null,
    p_available_from timestamptz default null,
    p_available_to timestamptz default null,
    p_is_active boolean default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_id uuid;
    ci public.catalog_items;
begin
    if v_uid is null or not public.is_admin() then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    if p_id is null then
        if p_code is null or p_category is null or p_name is null then
            raise exception 'code, category and name are required' using errcode = 'P0001';
        end if;
        insert into public.catalog_items (
            code, category, rarity, name, description, currency, price, preview_key, metadata,
            available_from, available_to, is_active
        )
        values (
            p_code, p_category, coalesce(p_rarity, 'common'), p_name, coalesce(p_description, '{}'::jsonb),
            coalesce(p_currency, 'coins'), coalesce(p_price, 0), p_preview_key, coalesce(p_metadata, '{}'::jsonb),
            p_available_from, p_available_to, coalesce(p_is_active, true)
        )
        returning id into v_id;
    else
        v_id := p_id;
        update public.catalog_items
        set code = coalesce(p_code, code),
            category = coalesce(p_category, category),
            rarity = coalesce(p_rarity, rarity),
            name = coalesce(p_name, name),
            description = coalesce(p_description, description),
            currency = coalesce(p_currency, currency),
            price = coalesce(p_price, price),
            preview_key = coalesce(p_preview_key, preview_key),
            metadata = coalesce(p_metadata, metadata),
            available_from = coalesce(p_available_from, available_from),
            available_to = coalesce(p_available_to, available_to),
            is_active = coalesce(p_is_active, is_active)
        where id = v_id;
        if not found then
            raise exception 'catalog item not found' using errcode = 'P0001';
        end if;
    end if;

    select * into ci from public.catalog_items where id = v_id;
    perform public._audit(v_uid, 'catalog_item.upsert', 'catalog_item', v_id, jsonb_build_object('code', ci.code));
    return public._catalog_json(ci);
end;
$$;

create or replace function public.admin_upsert_achievement(
    p_id uuid default null,
    p_code text default null,
    p_title jsonb default null,
    p_description jsonb default null,
    p_icon_key text default null,
    p_condition jsonb default null,
    p_reward_kind text default null,
    p_reward_amount integer default null,
    p_is_active boolean default null
)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_id uuid;
    a public.achievements;
begin
    if v_uid is null or not public.is_admin() then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    if p_id is null then
        if p_code is null or p_title is null then
            raise exception 'code and title are required' using errcode = 'P0001';
        end if;
        insert into public.achievements (code, title, description, icon_key, condition, reward_kind, reward_amount, is_active)
        values (
            p_code, p_title, coalesce(p_description, '{}'::jsonb), p_icon_key, coalesce(p_condition, '{}'::jsonb),
            p_reward_kind, coalesce(p_reward_amount, 0), coalesce(p_is_active, true)
        )
        returning id into v_id;
    else
        v_id := p_id;
        update public.achievements
        set code = coalesce(p_code, code),
            title = coalesce(p_title, title),
            description = coalesce(p_description, description),
            icon_key = coalesce(p_icon_key, icon_key),
            condition = coalesce(p_condition, condition),
            reward_kind = coalesce(p_reward_kind, reward_kind),
            reward_amount = coalesce(p_reward_amount, reward_amount),
            is_active = coalesce(p_is_active, is_active)
        where id = v_id;
        if not found then
            raise exception 'achievement not found' using errcode = 'P0001';
        end if;
    end if;

    select * into a from public.achievements where id = v_id;
    perform public._audit(v_uid, 'achievement.upsert', 'achievement', v_id, jsonb_build_object('code', a.code));
    return jsonb_build_object(
        'id', a.id, 'code', a.code, 'title', a.title, 'description', a.description,
        'icon_key', a.icon_key, 'condition', a.condition, 'reward_kind', a.reward_kind,
        'reward_amount', a.reward_amount, 'is_active', a.is_active
    );
end;
$$;

create or replace function public.admin_set_user_role(p_user_id uuid, p_role text)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    p public.profiles;
begin
    if v_uid is null or not public.is_admin() then
        raise exception 'forbidden' using errcode = '42501';
    end if;
    if p_role not in ('user', 'moderator', 'admin') then
        raise exception 'invalid role' using errcode = 'P0001';
    end if;

    update public.profiles set role = p_role where id = p_user_id returning * into p;
    if p.id is null then
        raise exception 'user not found' using errcode = 'P0001';
    end if;

    perform public._audit(v_uid, 'user.set_role', 'profile', p_user_id, jsonb_build_object('role', p_role));
    return public._profile_json(p);
end;
$$;

create or replace function public.get_admin_overview()
returns jsonb
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
declare
    v_uid uuid := auth.uid();
    v_reports jsonb;
    v_pending jsonb;
    v_districts jsonb;
begin
    if v_uid is null or not public.is_admin() then
        raise exception 'forbidden' using errcode = '42501';
    end if;

    select coalesce(jsonb_agg(jsonb_build_object(
        'id', r.id,
        'reporter_id', r.reporter_id,
        'reporter_name', (select p.display_name from public.profiles p where p.id = r.reporter_id),
        'target_type', r.target_type,
        'target_id', r.target_id,
        'reason', r.reason,
        'details', r.details,
        'status', r.status,
        'created_at', r.created_at
    ) order by r.created_at desc), '[]'::jsonb)
    into v_reports
    from (
        select * from public.moderation_reports order by created_at desc limit 20
    ) r;

    select coalesce(jsonb_agg(jsonb_build_object(
        'id', s.id,
        'user_id', s.user_id,
        'user_name', (select p.display_name from public.profiles p where p.id = s.user_id),
        'task_title', (select t.title from public.tasks t where t.id = s.task_id),
        'verification_type', s.verification_type,
        'proof_url', s.proof_url,
        'created_at', s.created_at
    ) order by s.created_at desc), '[]'::jsonb)
    into v_pending
    from (
        select * from public.task_submissions where status = 'pending' order by created_at desc limit 20
    ) s;

    select coalesce(jsonb_agg(jsonb_build_object(
        'id', d.id,
        'title', coalesce(d.names ->> 'ru', d.slug),
        'members', (select count(*)::integer from public.district_members m where m.district_id = d.id and m.left_at is null),
        'level', d.level,
        'total_xp', d.total_xp,
        'has_beast', exists (select 1 from public.beasts b where b.district_id = d.id)
    ) order by d.total_xp desc), '[]'::jsonb)
    into v_districts
    from (select * from public.districts where deleted_at is null order by total_xp desc limit 10) d;

    return jsonb_build_object(
        'counts', jsonb_build_object(
            'profiles', (select count(*)::integer from public.profiles where deleted_at is null),
            'districts', (select count(*)::integer from public.districts where deleted_at is null),
            'beasts', (select count(*)::integer from public.beasts),
            'pending_submissions', (select count(*)::integer from public.task_submissions where status = 'pending'),
            'open_reports', (select count(*)::integer from public.moderation_reports where status = 'open'),
            'active_events', (select count(*)::integer from public.events where is_active and ends_at > now() and starts_at <= now()),
            'active_tasks', (select count(*)::integer from public.tasks where is_active)
        ),
        'recent_reports', v_reports,
        'pending_submissions', v_pending,
        'top_districts', v_districts,
        'generated_at', now()
    );
end;
$$;

-- ---------------------------------------------------------------------------
-- Google Play purchase verification (called by verify-play-purchase Edge Function)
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
    v_role text := coalesce(current_setting('request.jwt.claim.role', true), '');
    p public.purchases;
begin
    if v_role <> 'service_role' and not coalesce(public.is_admin(), false) then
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

    select * into p from public.purchases where store = 'google_play' and purchase_token = p_purchase_token;
    if p.id is not null and p.status = 'verified' then
        if p.user_id <> p_user_id then
            raise exception 'purchase token already used' using errcode = 'P0001';
        end if;
        return jsonb_build_object('status', 'already_verified', 'wallet', public._wallet_json(p_user_id));
    end if;

    insert into public.purchases (user_id, product_id, store, purchase_token, order_id, status, verified_at, raw)
    values (p_user_id, p_product_id, 'google_play', p_purchase_token, p_order_id, 'verified', now(), coalesce(p_raw, '{}'::jsonb))
    on conflict (store, purchase_token)
    do update set
        status = 'verified',
        verified_at = now(),
        raw = coalesce(excluded.raw, '{}'::jsonb),
        order_id = coalesce(excluded.order_id, public.purchases.order_id)
    where public.purchases.user_id = excluded.user_id;

    perform public._add_wallet(
        p_user_id, 'crystals', p_crystals, 'google_play_purchase', null,
        'google-play-' || p_purchase_token
    );

    return jsonb_build_object('status', 'verified', 'wallet', public._wallet_json(p_user_id));
end;
$$;

-- ---------------------------------------------------------------------------
-- Privileges
-- ---------------------------------------------------------------------------

revoke execute on all functions in schema public from public, anon;

grant execute on function
    public.review_submission(uuid, text, text),
    public.admin_resolve_report(uuid, text, text, text),
    public.admin_upsert_district(uuid, uuid, text, jsonb, jsonb, integer, boolean),
    public.admin_upsert_species(uuid, text, jsonb, jsonb, text, jsonb, jsonb, boolean),
    public.admin_upsert_task(uuid, text, text, text, jsonb, jsonb, jsonb, text, integer, text, integer, integer, text, integer, boolean, timestamptz, timestamptz),
    public.admin_upsert_event(uuid, text, text, jsonb, jsonb, timestamptz, timestamptz, text, integer, jsonb, jsonb, boolean),
    public.admin_upsert_catalog_item(uuid, text, text, text, jsonb, jsonb, text, integer, text, jsonb, timestamptz, timestamptz, boolean),
    public.admin_upsert_achievement(uuid, text, jsonb, jsonb, text, jsonb, text, integer, boolean),
    public.admin_set_user_role(uuid, text),
    public.get_admin_overview()
to authenticated;

grant execute on all functions in schema public to service_role;
