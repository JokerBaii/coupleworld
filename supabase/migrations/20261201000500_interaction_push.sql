begin;

create table coupleworld_private.interaction_push_jobs (
    id uuid primary key default gen_random_uuid(),
    event_id uuid not null references public.interaction_events(id) on delete cascade,
    recipient_id uuid not null references auth.users(id) on delete cascade,
    installation_id uuid not null,
    provider text not null check (provider = 'vivo'),
    status text not null default 'pending' check (status in ('pending', 'sent', 'discarded')),
    attempts integer not null default 0,
    available_at timestamptz not null default now(),
    expires_at timestamptz not null default (now() + interval '1 hour'),
    lease_token uuid,
    unique (event_id, provider, installation_id)
);
create index pending_interaction_push_jobs on coupleworld_private.interaction_push_jobs(available_at)
    where status = 'pending';
alter table coupleworld_private.interaction_push_jobs enable row level security;
revoke all on coupleworld_private.interaction_push_jobs from public, anon, authenticated;

create function coupleworld_private.enqueue_interaction_push()
returns trigger
language plpgsql security definer
set search_path = ''
as $$
begin
    insert into coupleworld_private.interaction_push_jobs(event_id, recipient_id, installation_id, provider)
    select new.id, member.user_id, device.installation_id, device.provider
    from public.couple_members member
    join coupleworld_private.push_devices device on device.owner_id = member.user_id and device.provider = 'vivo'
    left join public.notification_preferences preference on preference.owner_id = member.user_id
        and preference.category = case when new.kind = 'mood' then 'mood' else 'interaction' end
    where member.couple_id = new.couple_id and member.user_id <> new.author_id
      and member.ended_at is null and coalesce(preference.enabled, true);
    return new;
end
$$;
revoke all on function coupleworld_private.enqueue_interaction_push() from public, anon, authenticated;

create trigger enqueue_interaction_push
after insert on public.interaction_events
for each row execute function coupleworld_private.enqueue_interaction_push();

create function coupleworld_private.interaction_push_route(p_job_id uuid)
returns table(registration_token text, kind text)
language sql stable
set search_path = ''
as $$
    select device.registration_token, event.kind
    from coupleworld_private.interaction_push_jobs job
    join public.interaction_events event on event.id = job.event_id
    join public.couples couple on couple.id = event.couple_id and couple.ended_at is null
    join public.couple_members recipient on recipient.couple_id = couple.id
        and recipient.user_id = job.recipient_id and recipient.ended_at is null
    join coupleworld_private.push_devices device on device.installation_id = job.installation_id
        and device.provider = job.provider and device.owner_id = job.recipient_id
    left join public.notification_preferences preference on preference.owner_id = job.recipient_id
        and preference.category = case when event.kind = 'mood' then 'mood' else 'interaction' end
    where job.id = p_job_id and job.recipient_id <> event.author_id and coalesce(preference.enabled, true)
$$;
revoke all on function coupleworld_private.interaction_push_route(uuid) from public, anon, authenticated;

create function coupleworld_private.discard_muted_interaction_push()
returns trigger
language plpgsql security definer
set search_path = ''
as $$
begin
    update coupleworld_private.interaction_push_jobs job
    set status = 'discarded', lease_token = null
    from public.interaction_events event
    where job.event_id = event.id and job.recipient_id = new.owner_id and job.status = 'pending'
      and new.category = case when event.kind = 'mood' then 'mood' else 'interaction' end;
    return new;
end
$$;
revoke all on function coupleworld_private.discard_muted_interaction_push() from public, anon, authenticated;

create trigger discard_muted_interaction_push
after insert or update on public.notification_preferences
for each row when (not new.enabled and new.category in ('interaction', 'mood'))
execute function coupleworld_private.discard_muted_interaction_push();

create function public.claim_interaction_push_jobs()
returns table(id uuid, event_id uuid, lease_token uuid, registration_token text, kind text, ttl_seconds integer)
language sql security definer
set search_path = ''
as $$
    with due as (
        select job.id, route.registration_token, route.kind
        from coupleworld_private.interaction_push_jobs job
        cross join lateral coupleworld_private.interaction_push_route(job.id) route
        where job.status = 'pending' and job.available_at <= now()
          and job.expires_at > now() + interval '60 seconds' and job.attempts < 6
        order by job.available_at, job.id
        limit 12
        for update of job skip locked
    )
    update coupleworld_private.interaction_push_jobs job
    set attempts = job.attempts + 1, available_at = now() + interval '90 seconds',
        lease_token = gen_random_uuid()
    from due
    where job.id = due.id
    returning job.id, job.event_id, job.lease_token, due.registration_token, due.kind,
        floor(extract(epoch from job.expires_at - now()))::integer
$$;

create function public.finish_interaction_push_job(
    p_id uuid, p_lease uuid, p_result text, p_registration_token text default null
)
returns boolean
language plpgsql security definer
set search_path = ''
as $$
declare
    changed coupleworld_private.interaction_push_jobs%rowtype;
begin
    if p_result is null or p_result not in ('sent', 'retry', 'invalid_registration') then
        raise exception 'Invalid push finish result' using errcode = '22023';
    end if;

    update coupleworld_private.interaction_push_jobs job
    set status = case
            when p_result = 'sent' then 'sent'
            when p_result = 'retry' and job.attempts < 6 and job.expires_at > now() + interval '60 seconds'
                then 'pending'
            else 'discarded'
        end,
        available_at = now() + make_interval(secs => least(30 * power(2, greatest(job.attempts - 1, 0)), 600)),
        lease_token = null
    where job.id = p_id and job.lease_token = p_lease and job.status = 'pending'
    returning * into changed;

    if not found then return false; end if;

    if p_result = 'invalid_registration' then
        delete from coupleworld_private.push_devices
        where provider = changed.provider and installation_id = changed.installation_id
          and owner_id = changed.recipient_id and registration_token = p_registration_token;
    end if;
    return true;
end
$$;

revoke all on function public.claim_interaction_push_jobs(), public.finish_interaction_push_job(uuid, uuid, text, text)
    from public, anon, authenticated;
grant execute on function public.claim_interaction_push_jobs(), public.finish_interaction_push_job(uuid, uuid, text, text)
    to service_role;

notify pgrst, 'reload schema';
commit;
