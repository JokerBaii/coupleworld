-- Run on a Supabase project after deploying interaction-push and adding both Vault entries.
begin;

create extension if not exists pg_net;
create extension if not exists pg_cron;

create or replace function coupleworld_private.wake_interaction_push()
returns void
language plpgsql security definer
set search_path = ''
as $$
declare
    project_url text;
    dispatch_secret text;
begin
    select decrypted_secret into project_url from vault.decrypted_secrets
    where name = 'interaction_push_project_url';
    select decrypted_secret into dispatch_secret from vault.decrypted_secrets
    where name = 'interaction_push_secret';
    if project_url is null or dispatch_secret is null then return; end if;

    perform net.http_post(
        url := rtrim(project_url, '/') || '/functions/v1/interaction-push',
        headers := jsonb_build_object('Content-Type', 'application/json',
            'x-push-dispatch-secret', dispatch_secret),
        body := '{}'::jsonb,
        timeout_milliseconds := 25000
    );
end
$$;

create or replace function coupleworld_private.wake_interaction_push_after_enqueue()
returns trigger
language plpgsql security definer
set search_path = ''
as $$
begin
    if exists (select 1 from new_push_jobs) then
        begin
            perform coupleworld_private.wake_interaction_push();
        exception when others then
            -- The event and its queued rows remain available to the scheduled retry.
            raise warning 'Could not wake interaction push worker (SQLSTATE %)', sqlstate;
        end;
    end if;
    return null;
end
$$;

revoke all on function coupleworld_private.wake_interaction_push(),
    coupleworld_private.wake_interaction_push_after_enqueue() from public, anon, authenticated;
drop trigger if exists wake_interaction_push on coupleworld_private.interaction_push_jobs;
create trigger wake_interaction_push
after insert on coupleworld_private.interaction_push_jobs
referencing new table as new_push_jobs
for each statement execute function coupleworld_private.wake_interaction_push_after_enqueue();

select cron.schedule('retry-interaction-push', '* * * * *', $job$
    select coupleworld_private.wake_interaction_push()
    where exists (
        select 1
        from coupleworld_private.interaction_push_jobs job
        cross join lateral coupleworld_private.interaction_push_route(job.id) route
        where job.status = 'pending' and job.available_at <= now()
          and job.expires_at > now() + interval '60 seconds' and job.attempts < 6
    );
$job$);
select cron.schedule('cleanup-interaction-push', '15 * * * *', $job$
    delete from coupleworld_private.interaction_push_jobs where expires_at < now() - interval '1 day';
$job$);

commit;
