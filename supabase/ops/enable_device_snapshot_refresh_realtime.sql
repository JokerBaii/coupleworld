-- Run after applying the device snapshot refresh migration on a Realtime-enabled project.
begin;

-- Preserve other topics' policies while keeping refresh hints private and server-authored.
drop policy if exists device_snapshot_refresh_topic_guard on realtime.messages;
create policy device_snapshot_refresh_topic_guard on realtime.messages
as restrictive for select to anon, authenticated
using (
    case when starts_with(topic, 'device-snapshot-refresh:')
        or starts_with((select realtime.topic()), 'device-snapshot-refresh:') then
        (select auth.uid()) is not null
        and coalesce((select auth.jwt()) ->> 'is_anonymous', 'false') = 'false'
        and topic = 'device-snapshot-refresh:' || (select auth.uid())::text
    else true end
);

drop policy if exists device_snapshot_refresh_receive on realtime.messages;
create policy device_snapshot_refresh_receive on realtime.messages
for select to authenticated
using (
    extension = 'broadcast'
    and topic = (select realtime.topic())
    and (select realtime.topic()) = 'device-snapshot-refresh:' || (select auth.uid())::text
);

drop policy if exists device_snapshot_refresh_server_only on realtime.messages;
create policy device_snapshot_refresh_server_only on realtime.messages
as restrictive for insert to anon, authenticated
with check (
    not coalesce(starts_with(topic, 'device-snapshot-refresh:'), false)
    and not coalesce(starts_with((select realtime.topic()), 'device-snapshot-refresh:'), false)
);

create or replace function coupleworld_private.broadcast_device_snapshot_refresh()
returns trigger language plpgsql security definer set search_path = ''
as $$
begin
    perform realtime.send(
        '{}'::jsonb,
        'requested',
        'device-snapshot-refresh:' || new.recipient_id::text,
        true
    );
    return new;
exception when others then
    -- The inbox remains readable through the authenticated RPC if Realtime is unavailable.
    raise warning 'Could not broadcast snapshot refresh (SQLSTATE %)', sqlstate;
    return new;
end
$$;

revoke all on function coupleworld_private.broadcast_device_snapshot_refresh()
    from public, anon, authenticated;

drop trigger if exists broadcast_device_snapshot_refresh on coupleworld_private.device_snapshot_refreshes;
create trigger broadcast_device_snapshot_refresh
after insert on coupleworld_private.device_snapshot_refreshes
for each row execute function coupleworld_private.broadcast_device_snapshot_refresh();

commit;
