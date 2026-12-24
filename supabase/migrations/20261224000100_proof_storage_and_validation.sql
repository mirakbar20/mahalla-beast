-- Mahalla Beast — task proof storage bucket, policies and submission validation triggers
-- Bucket path convention: task-proofs/<auth.uid()>/<uuid>.jpg

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('task-proofs', 'task-proofs', false, 5242880, array['image/jpeg', 'image/png'])
on conflict (id) do update set
    public = false,
    file_size_limit = 5242880,
    allowed_mime_types = array['image/jpeg', 'image/png'];

-- Users upload only into their own folder.
drop policy if exists task_proofs_insert_own on storage.objects;
create policy task_proofs_insert_own on storage.objects
    for insert to authenticated
    with check (
        bucket_id = 'task-proofs'
        and (storage.foldername(name))[1] = (select auth.uid())::text
    );

-- Users can read their own proofs; moderators and admins can read all proofs.
drop policy if exists task_proofs_select_own_or_moderator on storage.objects;
create policy task_proofs_select_own_or_moderator on storage.objects
    for select to authenticated
    using (
        bucket_id = 'task-proofs'
        and (
            (storage.foldername(name))[1] = (select auth.uid())::text
            or public.is_moderator()
        )
    );

-- Moderators can remove proofs that violate the rules.
drop policy if exists task_proofs_delete_moderator on storage.objects;
create policy task_proofs_delete_moderator on storage.objects
    for delete to authenticated
    using (bucket_id = 'task-proofs' and public.is_moderator());

-- ---------------------------------------------------------------------------
-- Proof path validation: submitted proof_url must point to a real object in the
-- caller's own folder in the private task-proofs bucket.
-- ---------------------------------------------------------------------------

create or replace function public._validate_proof_reference()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
    if new.verification_type in ('photo', 'moderation') and new.proof_url is not null then
        if new.proof_url not like (new.user_id::text || '/%') then
            raise exception 'invalid proof path' using errcode = 'P0001';
        end if;
        if not exists (
            select 1 from storage.objects o
            where o.bucket_id = 'task-proofs' and o.name = new.proof_url
        ) then
            raise exception 'proof file not found' using errcode = 'P0001';
        end if;
    end if;
    return new;
end;
$$;

drop trigger if exists task_submissions_validate_proof on public.task_submissions;
create trigger task_submissions_validate_proof
before insert on public.task_submissions
for each row execute function public._validate_proof_reference();

-- ---------------------------------------------------------------------------
-- Health Connect metadata validation:
-- source must be health_connect, value must reach the task target and stay
-- within a plausible step range.
-- ---------------------------------------------------------------------------

create or replace function public._validate_health_connect_metadata()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
    t public.tasks;
    v_value bigint;
begin
    if new.verification_type <> 'health_connect' then
        return new;
    end if;

    if coalesce(new.proof_metadata ->> 'source', '') <> 'health_connect' then
        raise exception 'health_connect metadata required' using errcode = 'P0001';
    end if;

    begin
        v_value := (new.proof_metadata ->> 'value')::bigint;
    exception
        when others then
            raise exception 'health_connect value must be a number' using errcode = 'P0001';
    end;
    if v_value is null then
        raise exception 'health_connect value is required' using errcode = 'P0001';
    end if;

    select * into t from public.tasks where id = new.task_id;
    if t.id is null then
        raise exception 'task not found' using errcode = 'P0001';
    end if;
    if v_value < t.target_value then
        raise exception 'health_connect target not reached' using errcode = 'P0001';
    end if;
    if v_value > 5000000 then
        raise exception 'health_connect value out of range' using errcode = 'P0001';
    end if;

    return new;
end;
$$;

drop trigger if exists task_submissions_validate_health on public.task_submissions;
create trigger task_submissions_validate_health
before insert on public.task_submissions
for each row execute function public._validate_health_connect_metadata();

revoke execute on function public._validate_proof_reference() from public, anon;
revoke execute on function public._validate_health_connect_metadata() from public, anon;
