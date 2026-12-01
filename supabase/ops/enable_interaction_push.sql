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
    dispatched_at text;
    dispatch_signature text;
begin
    select decrypted_secret into project_url from vault.decrypted_secrets
    where name = 'interaction_push_project_url';
    select decrypted_secret into dispatch_secret from vault.decrypted_secrets
    where name = 'interaction_push_secret';
    if project_url is null or dispatch_secret is null then return; end if;

    dispatched_at := floor(extract(epoch from clock_timestamp()))::bigint::text;
    dispatch_signature := encode(
        extensions.hmac('interaction-push:v1:' || dispatched_at, dispatch_secret, 'sha256'),
        'hex'
    );
    perform net.http_post(
        url := rtrim(project_url, '/') || '/functions/v1/interaction-push',
        headers := jsonb_build_object('Content-Type', 'application/json',
            'x-push-dispatch-timestamp', dispatched_at,
            'x-push-dispatch-signature', dispatch_signature),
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
    from generate_series(1, coupleworld_private.interaction_push_retry_batches());
$job$);
select cron.schedule('cleanup-interaction-push', '15 * * * *', $job$
    delete from coupleworld_private.interaction_push_jobs where expires_at < now() - interval '1 day';
$job$);

commit;
