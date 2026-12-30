--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-chat-core — a system message may carry a stable code and its parameters so the apps can translate it.

--changeset tnt-chat-core:003 labels:chat
-- comment: Nullable and additive: existing rows keep content as their only text. system_params is a JSON object of strings.
ALTER TABLE tnt_chat_messages ADD COLUMN IF NOT EXISTS system_code   VARCHAR(60);
ALTER TABLE tnt_chat_messages ADD COLUMN IF NOT EXISTS system_params TEXT;

-- rollback ALTER TABLE tnt_chat_messages DROP COLUMN IF EXISTS system_params; ALTER TABLE tnt_chat_messages DROP COLUMN IF EXISTS system_code;
