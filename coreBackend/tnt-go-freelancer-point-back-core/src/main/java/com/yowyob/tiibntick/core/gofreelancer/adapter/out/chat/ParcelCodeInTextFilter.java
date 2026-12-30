package com.yowyob.tiibntick.core.gofreelancer.adapter.out.chat;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatContentFilter;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * A handover code typed as plain text in the chat of a parcel is hidden (D-343): the six digits become {@code ••••••}
 * for everyone, so the code is never stored nor shown in clear outside the sealed code messages. The author is told in
 * the answer to the post ({@code warning: CONTENT_MASKED}) to use "send the code" instead. A code is never accepted
 * from a text message.
 *
 * <p>A six-digit number that is an amount, a distance or a weight (followed by a unit) is left as it is.</p>
 */
@Component
public class ParcelCodeInTextFilter implements ChatContentFilter {

    static final String MASK = "••••••";
    private static final Pattern SIX_DIGITS = Pattern.compile(
            "(?<![\\d.,])\\d{6}(?![\\d])(?!\\s?(?:xaf|fcfa|cfa|f\\b|€|eur|km|kg|m\\b|g\\b|%))", Pattern.CASE_INSENSITIVE);

    @Override
    public Mono<String> screen(String contextType, UUID contextId, UUID sender, String content) {
        if (content == null || !ParcelParticipationPolicy.CONTEXT_TYPE.equals(contextType)) {
            return Mono.justOrEmpty(content);
        }
        return Mono.just(SIX_DIGITS.matcher(content).replaceAll(MASK));
    }
}
