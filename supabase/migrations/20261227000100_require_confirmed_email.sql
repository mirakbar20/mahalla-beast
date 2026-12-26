-- Mahalla Beast — an account with an unconfirmed email cannot use the API
--
-- "Confirm email" in the dashboard is what normally keeps such people out: no confirmation, no session. This is the
-- second lock. It also closes the door when that switch is changed by mistake, or when "Allow unverified email sign
-- in" hands out a session early. PostgREST runs this function before every request.

create or replace function public.check_request()
returns void
language plpgsql
stable
security definer
set search_path = public, pg_temp
as $$
begin
    if auth.uid() is not null and exists (
        select 1
        from auth.users u
        where u.id = auth.uid()
          and u.email_confirmed_at is null
          and u.phone_confirmed_at is null
    ) then
        raise exception 'email not confirmed' using errcode = '42501', hint = 'Open the link from the letter and sign in again.';
    end if;
end;
$$;

revoke execute on function public.check_request() from public;
grant execute on function public.check_request() to anon, authenticated, service_role;

do $$
begin
    -- The role exists on Supabase, but not in the tests that run on a plain Postgres.
    if exists (select 1 from pg_roles where rolname = 'authenticator') then
        alter role authenticator set pgrst.db_pre_request = 'public.check_request';
        notify pgrst, 'reload config';
    end if;
end;
$$;
