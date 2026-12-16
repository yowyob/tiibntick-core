-- The negotiation chat now lives in tnt-chat-core (context NEGOTIATION: context_id = announcement, thread_id = the
-- delivery person's user id). Copies what gofp_negotiation_messages holds into the chat tables, keeping every message
-- id, so nothing is lost and clients that hold ids keep working. Idempotent (ON CONFLICT DO NOTHING): running it
-- again, or after new legacy rows, copies only what is missing. The legacy table is NOT dropped (destructive change:
-- needs a maintainer decision once the copy is verified in production).
-- Legacy timestamps are TIMESTAMP written in UTC; the chat uses TIMESTAMPTZ.

INSERT INTO tnt_chat_conversations (id, context_type, context_id, thread_id, status, created_at, last_message_at)
SELECT gen_random_uuid(), 'NEGOTIATION', m.announcement_id, m.thread_user_id, 'OPEN',
       MIN(m.created_at) AT TIME ZONE 'UTC', MAX(m.created_at) AT TIME ZONE 'UTC'
FROM gofp_negotiation_messages m
GROUP BY m.announcement_id, m.thread_user_id
ON CONFLICT (context_type, context_id, thread_id) DO NOTHING;

-- the delivery person owning the thread, and everybody who wrote in it
INSERT INTO tnt_chat_participants (conversation_id, user_id, role)
SELECT c.id, c.thread_id, 'FREELANCER'
FROM tnt_chat_conversations c
WHERE c.context_type = 'NEGOTIATION'
  AND EXISTS (SELECT 1 FROM gofp_negotiation_messages m
              WHERE m.announcement_id = c.context_id AND m.thread_user_id = c.thread_id)
ON CONFLICT (conversation_id, user_id) DO NOTHING;

INSERT INTO tnt_chat_participants (conversation_id, user_id, role)
SELECT DISTINCT c.id, m.sender_user_id, m.sender_role
FROM gofp_negotiation_messages m
JOIN tnt_chat_conversations c ON c.context_type = 'NEGOTIATION' AND c.context_id = m.announcement_id
                              AND c.thread_id = m.thread_user_id
ON CONFLICT (conversation_id, user_id) DO NOTHING;

INSERT INTO tnt_chat_messages (id, conversation_id, sender_id, sender_role, kind, content, created_at, read_at,
                               removed_at)
SELECT m.id, c.id, m.sender_user_id, m.sender_role, 'TEXT', m.content,
       m.created_at AT TIME ZONE 'UTC', m.read_at AT TIME ZONE 'UTC',
       CASE WHEN m.content = '[message removed by moderation]'
            THEN COALESCE(m.read_at, m.created_at) AT TIME ZONE 'UTC' END
FROM gofp_negotiation_messages m
JOIN tnt_chat_conversations c ON c.context_type = 'NEGOTIATION' AND c.context_id = m.announcement_id
                              AND c.thread_id = m.thread_user_id
ON CONFLICT (id) DO NOTHING;
