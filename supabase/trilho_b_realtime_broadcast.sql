-- ═══════════════════════════════════════════════════════════
-- TRILHO B — REALTIME VIA BROADCAST (RLS FECHADO)
-- Restaura entrega em tempo real para chat e notificações sem
-- reabrir RLS nas tabelas messages, conversations e app_notifications.
-- ═══════════════════════════════════════════════════════════

-- ─── 1. Garantir que messages e app_notifications estão na publicação supabase_realtime ───
DO $$
DECLARE
  v_table TEXT;
BEGIN
  FOREACH v_table IN ARRAY ARRAY['messages', 'app_notifications']
  LOOP
    IF NOT EXISTS (
      SELECT 1
      FROM pg_publication_tables
      WHERE pubname = 'supabase_realtime'
        AND schemaname = 'public'
        AND tablename = v_table
    ) THEN
      EXECUTE format('ALTER PUBLICATION supabase_realtime ADD TABLE public.%I', v_table);
    END IF;
  END LOOP;
END
$$;

-- ─── 2. Trigger de Broadcast para novas mensagens e atualizações (entrega/edição) ───
CREATE OR REPLACE FUNCTION public.broadcast_new_message()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, realtime
AS $$
DECLARE
  v_conv_id TEXT := trim(coalesce(NEW.conversation_id, ''));
  v_sender_id TEXT := trim(coalesce(NEW.sender_id, ''));
  v_peer_id TEXT := '';
  v_initiator_id TEXT := '';
BEGIN
  IF v_conv_id = '' THEN
    RETURN NEW;
  END IF;

  -- Canal direto da conversa (realtime:conversation:<conversation_id>)
  PERFORM realtime.broadcast_changes(
    'conversation:' || v_conv_id,
    TG_OP,
    TG_OP,
    TG_TABLE_NAME,
    TG_TABLE_SCHEMA,
    NEW,
    OLD
  );

  -- Canal pessoal dos restantes participantes para conversas recém-iniciadas
  SELECT coalesce(peer_id, ''), coalesce(initiator_id, '')
    INTO v_peer_id, v_initiator_id
    FROM public.conversations
   WHERE id = v_conv_id
   LIMIT 1;

  IF trim(v_peer_id) <> '' AND trim(v_peer_id) <> v_sender_id THEN
    PERFORM realtime.broadcast_changes(
      'user_chat:' || trim(v_peer_id),
      TG_OP,
      TG_OP,
      TG_TABLE_NAME,
      TG_TABLE_SCHEMA,
      NEW,
      OLD
    );
  END IF;

  IF trim(v_initiator_id) <> ''
     AND trim(v_initiator_id) <> v_sender_id
     AND trim(v_initiator_id) <> trim(v_peer_id) THEN
    PERFORM realtime.broadcast_changes(
      'user_chat:' || trim(v_initiator_id),
      TG_OP,
      TG_OP,
      TG_TABLE_NAME,
      TG_TABLE_SCHEMA,
      NEW,
      OLD
    );
  END IF;

  RETURN NEW;
END;
$$;

REVOKE EXECUTE ON FUNCTION public.broadcast_new_message() FROM PUBLIC, anon, authenticated;

DROP TRIGGER IF EXISTS trg_broadcast_new_message ON public.messages;
CREATE TRIGGER trg_broadcast_new_message
  AFTER INSERT OR UPDATE ON public.messages
  FOR EACH ROW
  EXECUTE FUNCTION public.broadcast_new_message();

-- ─── 3. Trigger de Broadcast para novas notificações ───
CREATE OR REPLACE FUNCTION public.broadcast_new_notification()
RETURNS trigger
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, realtime
AS $$
DECLARE
  v_device_id TEXT := trim(coalesce(NEW.device_id, ''));
BEGIN
  IF v_device_id <> '' THEN
    PERFORM realtime.broadcast_changes(
      'notifications:' || v_device_id,
      TG_OP,
      TG_OP,
      TG_TABLE_NAME,
      TG_TABLE_SCHEMA,
      NEW,
      OLD
    );
  END IF;

  RETURN NEW;
END;
$$;

REVOKE EXECUTE ON FUNCTION public.broadcast_new_notification() FROM PUBLIC, anon, authenticated;

DROP TRIGGER IF EXISTS trg_broadcast_new_notification ON public.app_notifications;
CREATE TRIGGER trg_broadcast_new_notification
  AFTER INSERT ON public.app_notifications
  FOR EACH ROW
  EXECUTE FUNCTION public.broadcast_new_notification();

-- ─── 4. Verificação das tabelas na publicação supabase_realtime ───
SELECT pubname, schemaname, tablename
FROM pg_publication_tables
WHERE pubname = 'supabase_realtime'
ORDER BY tablename;

NOTIFY pgrst, 'reload schema';
