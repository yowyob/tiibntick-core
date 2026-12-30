package com.yowyob.tiibntick.core.linkback.application.port.in;

import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * What a change of a person's standing does to Link (LA-3, D-292): a suspended or banned person leaves the map, the
 * leaderboard names and the searches of everybody else; a restricted or active one is visible again. Restricted keeps
 * read access, so it hides nothing.
 */
public interface ApplyAccountStandingUseCase {

    /** @return how many of the person's nodes changed visibility */
    Mono<Long> applyStanding(UUID userId, String standing);

    /** Whether this standing takes the person off the Link map. */
    static boolean hides(String standing) {
        return "SUSPENDED".equals(standing) || "BANNED".equals(standing);
    }
}
