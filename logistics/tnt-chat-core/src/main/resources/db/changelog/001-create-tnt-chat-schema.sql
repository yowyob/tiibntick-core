--liquibase formatted sql

--changeset chat-core:001-create-tnt-chat-schema
--comment: The platform chat. A conversation is attached to a business context (context_type + context_id) and to one thread inside it (thread_id: e.g. the delivery person a negotiation is with); no tenant, no product table. Messages keep their row when moderated (the text is replaced), the original text lives only in the immutable admin journal. Files are referenced (file_ref = a storage key or URL owned by the file module), never stored here.

CREATE TABLE IF NOT EXISTS tnt_chat_conversations (
    id              UUID         PRIMARY KEY,
    context_type    VARCHAR(40)  NOT NULL,
    context_id      UUID         NOT NULL,
    thread_id       UUID         NOT NULL,
    status          VARCHAR(12)  NOT NULL DEFAULT 'OPEN',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    closed_at       TIMESTAMPTZ,
    last_message_at TIMESTAMPTZ,
    CONSTRAINT uq_tnt_chat_conversation UNIQUE (context_type, context_id, thread_id),
    CONSTRAINT chk_tnt_chat_conversation_status CHECK (status IN ('OPEN', 'CLOSED'))
);
CREATE INDEX IF NOT EXISTS idx_tnt_chat_conversations_context ON tnt_chat_conversations (context_type, context_id);
CREATE INDEX IF NOT EXISTS idx_tnt_chat_conversations_last ON tnt_chat_conversations (last_message_at DESC);

CREATE TABLE IF NOT EXISTS tnt_chat_participants (
    conversation_id UUID         NOT NULL REFERENCES tnt_chat_conversations (id) ON DELETE CASCADE,
    user_id         UUID         NOT NULL,
    role            VARCHAR(30)  NOT NULL,
    joined_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    last_read_at    TIMESTAMPTZ,
    muted           BOOLEAN      NOT NULL DEFAULT FALSE,
    archived        BOOLEAN      NOT NULL DEFAULT FALSE,
    PRIMARY KEY (conversation_id, user_id)
);
CREATE INDEX IF NOT EXISTS idx_tnt_chat_participants_user ON tnt_chat_participants (user_id);

CREATE TABLE IF NOT EXISTS tnt_chat_messages (
    id              UUID         PRIMARY KEY,
    conversation_id UUID         NOT NULL REFERENCES tnt_chat_conversations (id) ON DELETE CASCADE,
    sender_id       UUID         NOT NULL,
    sender_role     VARCHAR(30)  NOT NULL,
    kind            VARCHAR(12)  NOT NULL DEFAULT 'TEXT',
    content         TEXT         NOT NULL DEFAULT '',
    reply_to_id     UUID         REFERENCES tnt_chat_messages (id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    read_at         TIMESTAMPTZ,
    edited_at       TIMESTAMPTZ,
    pinned_at       TIMESTAMPTZ,
    pinned_by       UUID,
    removed_at      TIMESTAMPTZ,
    removed_by      UUID,
    CONSTRAINT chk_tnt_chat_message_kind CHECK (kind IN ('TEXT', 'ATTACHMENT', 'SYSTEM')),
    CONSTRAINT chk_tnt_chat_message_content CHECK (kind <> 'TEXT' OR length(btrim(content)) > 0)
);
CREATE INDEX IF NOT EXISTS idx_tnt_chat_messages_conversation ON tnt_chat_messages (conversation_id, created_at);
CREATE INDEX IF NOT EXISTS idx_tnt_chat_messages_sender ON tnt_chat_messages (conversation_id, sender_id, created_at);
CREATE INDEX IF NOT EXISTS idx_tnt_chat_messages_pinned ON tnt_chat_messages (conversation_id) WHERE pinned_at IS NOT NULL;

CREATE TABLE IF NOT EXISTS tnt_chat_attachments (
    id              UUID         PRIMARY KEY,
    message_id      UUID         NOT NULL REFERENCES tnt_chat_messages (id) ON DELETE CASCADE,
    file_ref        TEXT         NOT NULL,
    file_name       VARCHAR(255) NOT NULL,
    mime_type       VARCHAR(100) NOT NULL,
    size_bytes      BIGINT       NOT NULL CHECK (size_bytes >= 0)
);
CREATE INDEX IF NOT EXISTS idx_tnt_chat_attachments_message ON tnt_chat_attachments (message_id);

CREATE TABLE IF NOT EXISTS tnt_chat_reactions (
    message_id      UUID         NOT NULL REFERENCES tnt_chat_messages (id) ON DELETE CASCADE,
    user_id         UUID         NOT NULL,
    emoji           VARCHAR(16)  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (message_id, user_id, emoji)
);

CREATE TABLE IF NOT EXISTS tnt_chat_blocks (
    blocker_id      UUID         NOT NULL,
    blocked_id      UUID         NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (blocker_id, blocked_id),
    CONSTRAINT chk_tnt_chat_block_self CHECK (blocker_id <> blocked_id)
);

CREATE TABLE IF NOT EXISTS tnt_chat_reports (
    id              UUID         PRIMARY KEY,
    message_id      UUID         NOT NULL REFERENCES tnt_chat_messages (id) ON DELETE CASCADE,
    reporter_id     UUID         NOT NULL,
    reason          TEXT         NOT NULL,
    status          VARCHAR(12)  NOT NULL DEFAULT 'OPEN',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at     TIMESTAMPTZ,
    resolved_by     UUID,
    resolution      TEXT,
    CONSTRAINT uq_tnt_chat_report UNIQUE (message_id, reporter_id),
    CONSTRAINT chk_tnt_chat_report_status CHECK (status IN ('OPEN', 'RESOLVED', 'DISMISSED'))
);
CREATE INDEX IF NOT EXISTS idx_tnt_chat_reports_status ON tnt_chat_reports (status, created_at DESC);
