--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-chat-core — a CODE message kind carries a sealed handover code of a parcel (D-270).

--changeset tnt-chat-core:002 labels:chat
-- comment: Widen the message kind check with CODE; existing rows keep their kind.
ALTER TABLE tnt_chat_messages DROP CONSTRAINT IF EXISTS chk_tnt_chat_message_kind;
ALTER TABLE tnt_chat_messages ADD CONSTRAINT chk_tnt_chat_message_kind CHECK (kind IN ('TEXT', 'ATTACHMENT', 'SYSTEM', 'CODE'));

-- rollback ALTER TABLE tnt_chat_messages DROP CONSTRAINT IF EXISTS chk_tnt_chat_message_kind; ALTER TABLE tnt_chat_messages ADD CONSTRAINT chk_tnt_chat_message_kind CHECK (kind IN ('TEXT', 'ATTACHMENT', 'SYSTEM'));
