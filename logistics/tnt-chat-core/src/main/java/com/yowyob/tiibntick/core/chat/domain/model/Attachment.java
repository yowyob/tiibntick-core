package com.yowyob.tiibntick.core.chat.domain.model;

import java.util.UUID;

/**
 * A file carried by a message. The chat never stores bytes: {@code fileRef} is the storage key or URL the file module
 * (or an external storage) gave when the file was uploaded.
 */
public record Attachment(UUID id, UUID messageId, String fileRef, String fileName, String mimeType, long sizeBytes) {
}
