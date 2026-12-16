package com.yowyob.tiibntick.core.chat.application.port.out;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Screens the text of a message before it is stored: a product plugs rules here (hide phone numbers until a deal is
 * made, banned words, links…). Returns the text to store (possibly rewritten) or fails with
 * {@code IllegalArgumentException} to refuse the message. The default lets everything through.
 */
public interface ChatContentFilter {

    Mono<String> screen(String contextType, UUID contextId, UUID sender, String content);
}
