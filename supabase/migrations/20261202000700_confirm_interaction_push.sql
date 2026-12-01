begin;

create function public.confirm_interaction_push_job(
    p_id uuid, p_lease uuid, p_registration_token text
)
returns integer
language sql stable security definer
set search_path = ''
as $$
    select least(3600, floor(extract(epoch from job.expires_at - statement_timestamp())))::integer
    from coupleworld_private.interaction_push_jobs job
    cross join lateral coupleworld_private.interaction_push_route(job.id) route
    where job.id = p_id and job.status = 'pending' and job.lease_token = p_lease
      and job.available_at > statement_timestamp()
      and job.expires_at >= statement_timestamp() + interval '60 seconds'
      and route.registration_token = p_registration_token
$$;

revoke all on function public.confirm_interaction_push_job(uuid, uuid, text)
    from public, anon, authenticated;
grant execute on function public.confirm_interaction_push_job(uuid, uuid, text)
    to service_role;

notify pgrst, 'reload schema';
commit;
