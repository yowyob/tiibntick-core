package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.CourierSearchStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.UUID;

/**
 * A relay counter looks for the courier who comes next, to send them the exit code of a parcel (D-344). Only a counter
 * that may hand parcels over at that relay point can search; at least three characters (or a whole phone number);
 * the answer is small and never shows a phone, an e-mail or a full last name.
 */
@Service
@RequiredArgsConstructor
public class CourierSearchService {

    public static final String QUERY_TOO_SHORT = "SEARCH_TOO_SHORT";
    public static final String QUERY_TOO_LONG = "SEARCH_TOO_LONG";
    static final int MIN_CHARS = 3;
    static final int MAX_RESULTS = 10;
    static final int MAX_CHARS = 100;
    /** Searches allowed per counter user per minute: the phone search must not be a way to list couriers. */
    static final int PER_MINUTE = 30;
    public static final String TOO_MANY = "SEARCH_RATE_LIMITED";

    private final RelayPointAccessGuard guard;
    private final CourierSearchStore store;
    private final java.util.concurrent.ConcurrentHashMap<UUID, java.util.ArrayDeque<Long>> recent = new java.util.concurrent.ConcurrentHashMap<>();

    public Flux<CourierSearchStore.Found> search(UUID relayPointId, TntSecurityContext ctx, String query) {
        String q = query == null ? "" : query.strip();
        long digits = q.chars().filter(Character::isDigit).count();
        boolean phone = digits >= 8 && q.chars().allMatch(c -> Character.isDigit(c) || " +-.()".indexOf(c) >= 0);
        if (!phone && q.length() < MIN_CHARS) {
            return Flux.error(new CodedStatusException(HttpStatus.BAD_REQUEST, QUERY_TOO_SHORT,
                    "Tapez au moins " + MIN_CHARS + " caractères du nom, ou le numéro complet"));
        }
        if (q.length() > MAX_CHARS) {
            return Flux.error(new CodedStatusException(HttpStatus.BAD_REQUEST, QUERY_TOO_LONG,
                    "La recherche ne dépasse pas " + MAX_CHARS + " caractères"));
        }
        return guard.requireOnPoint(relayPointId, ctx, a -> a.hasPermission("delivery", "relay-handoff"))
                .flatMapMany(rp -> !allow(ctx.userId())
                        ? Flux.<CourierSearchStore.Found>error(new CodedStatusException(HttpStatus.TOO_MANY_REQUESTS, TOO_MANY,
                                "Trop de recherches, réessayez dans une minute"))
                        : phone
                        ? store.byPhoneDigits(q.replaceAll("\\D", ""), MAX_RESULTS)
                        : store.byName(q, MAX_RESULTS));
    }

    private boolean allow(UUID caller) {
        long now = System.currentTimeMillis();
        java.util.ArrayDeque<Long> window = recent.computeIfAbsent(caller, k -> new java.util.ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && window.peekFirst() < now - 60_000L) {
                window.pollFirst();
            }
            if (window.size() >= PER_MINUTE) {
                return false;
            }
            window.addLast(now);
            return true;
        }
    }
}
