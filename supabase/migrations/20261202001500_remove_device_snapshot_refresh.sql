begin;

drop trigger cancel_device_snapshot_refreshes on public.sharing_settings;
drop trigger if exists broadcast_device_snapshot_refresh on coupleworld_private.device_snapshot_refreshes;
drop function if exists coupleworld_private.broadcast_device_snapshot_refresh();

do $$
begin
    if to_regclass('realtime.messages') is not null then
        drop policy if exists device_snapshot_refresh_topic_guard on realtime.messages;
        drop policy if exists device_snapshot_refresh_receive on realtime.messages;
        drop policy if exists device_snapshot_refresh_server_only on realtime.messages;
    end if;
end
$$;

drop function public.request_device_snapshot_refresh(uuid, uuid),
    public.get_device_snapshot_refresh(uuid, uuid),
    public.get_pending_device_snapshot_refresh(uuid),
    public.complete_device_snapshot_refresh(uuid, uuid, integer, boolean),
    public.complete_device_snapshot_refresh(uuid, uuid, integer, boolean, integer);

drop function coupleworld_private.request_device_snapshot_refresh(uuid, uuid),
    coupleworld_private.get_device_snapshot_refresh(uuid, uuid),
    coupleworld_private.get_pending_device_snapshot_refresh(uuid),
    coupleworld_private.complete_device_snapshot_refresh(uuid, uuid, integer, boolean),
    coupleworld_private.complete_device_snapshot_refresh(uuid, uuid, integer, boolean, integer),
    coupleworld_private.cancel_device_snapshot_refreshes(),
    coupleworld_private.device_snapshot_refresh_status(coupleworld_private.device_snapshot_refreshes);

drop table coupleworld_private.device_snapshot_refreshes;

notify pgrst, 'reload schema';
commit;
