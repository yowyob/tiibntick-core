package com.yowyob.tiibntick.core.gofreelancer.adapter.out.chat;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatParticipationPolicy;
import com.yowyob.tiibntick.core.chat.domain.model.ChatAccess;
import com.yowyob.tiibntick.core.chat.domain.model.ParticipantRef;
import com.yowyob.tiibntick.core.chat.domain.model.ThreadRef;
import com.yowyob.tiibntick.core.gofreelancer.application.service.ParcelParties;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Who may talk to whom about a parcel (chat context {@value #CONTEXT_TYPE}, D-270). The context is the delivery; a
 * conversation is the <b>pair</b> of two parties of the parcel, never the whole group: a code sent to the courier must
 * not be readable by the recipient, nor the other way round. The thread id is derived from the delivery and the two
 * parties, so each pair always lands in the same thread; {@code with} names the other party (a user id, or the id of a
 * relay point for its counter).
 */
@Component
@RequiredArgsConstructor
public class ParcelParticipationPolicy implements ChatParticipationPolicy {

    public static final String CONTEXT_TYPE = "PARCEL";
    public static final String OWNER = "CLIENT";
    public static final String COURIER = "FREELANCER";
    public static final String RECIPIENT = "RECIPIENT";
    public static final String COUNTER = "RELAY";

    private final ParcelParties parties;

    /** One side of a conversation: a person, or a relay counter (key = the point, people = its staff). */
    public record Party(UUID key, String role, Set<UUID> users) {
        boolean has(UUID user) {
            return users.contains(user);
        }
    }

    @Override
    public boolean supports(String contextType) {
        return CONTEXT_TYPE.equals(contextType);
    }

    @Override
    public Mono<ChatAccess> authorize(String contextType, UUID deliveryId, UUID caller, UUID with) {
        return parties.ofDelivery(deliveryId).map(ctx -> {
            List<Party> all = partiesOf(ctx);
            List<Party> mine = all.stream().filter(p -> p.has(caller)).toList();
            if (mine.isEmpty()) {
                throw new AccessDeniedException("You do not take part in this parcel");
            }
            if (with == null) {
                throw new IllegalArgumentException("with is required: the person (or relay point) you talk to");
            }
            Party other = all.stream().filter(p -> answers(ctx, p, with)).findFirst()
                    .orElseThrow(() -> new AccessDeniedException("This party does not take part in this parcel"));
            Party me = mine.stream().filter(p -> !p.key().equals(other.key())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("You cannot talk to yourself"));
            return access(deliveryId, me, other);
        });
    }

    @Override
    public Flux<ThreadRef> threads(String contextType, UUID deliveryId, UUID caller) {
        return parties.ofDelivery(deliveryId).flatMapMany(ctx -> {
            List<Party> all = partiesOf(ctx);
            List<Party> mine = all.stream().filter(p -> p.has(caller)).toList();
            if (mine.isEmpty()) {
                return Flux.error(new AccessDeniedException("You do not take part in this parcel"));
            }
            List<ThreadRef> refs = new ArrayList<>();
            for (Party me : mine) {
                for (Party other : all) {
                    if (!other.key().equals(me.key()) && mine.stream().noneMatch(m -> m.key().equals(other.key()))) {
                        refs.add(new ThreadRef(other.key(), threadId(deliveryId, me.key(), other.key())));
                    }
                }
            }
            return Flux.fromIterable(refs);
        });
    }

    /** Every party of the parcel that exists as an account or a counter. */
    public static List<Party> partiesOf(ParcelParties.Context ctx) {
        List<Party> all = new ArrayList<>();
        all.add(new Party(ctx.ownerUserId(), OWNER, Set.of(ctx.ownerUserId())));
        if (ctx.courierUserId() != null) {
            all.add(new Party(ctx.courierUserId(), COURIER, Set.of(ctx.courierUserId())));
        }
        if (ctx.recipientUserId() != null) {
            all.add(new Party(ctx.recipientUserId(), RECIPIENT, Set.of(ctx.recipientUserId())));
        }
        for (ParcelParties.Counter c : ctx.counters()) {
            all.add(new Party(c.point().getId(), COUNTER, c.staff()));
        }
        return all;
    }

    private static boolean answers(ParcelParties.Context ctx, Party p, UUID with) {
        if (COUNTER.equals(p.role())) {
            ParcelParties.Counter c = ctx.counter(with);
            return c != null && c.point().getId().equals(p.key());
        }
        return p.key().equals(with);
    }

    private static ChatAccess access(UUID deliveryId, Party me, Party other) {
        List<ParticipantRef> people = new ArrayList<>();
        Set<UUID> seen = new java.util.HashSet<>();
        me.users().forEach(u -> { if (seen.add(u)) people.add(new ParticipantRef(u, me.role())); });
        other.users().forEach(u -> { if (seen.add(u)) people.add(new ParticipantRef(u, other.role())); });
        return new ChatAccess(me.role(), threadId(deliveryId, me.key(), other.key()), people);
    }

    /** The same pair always gives the same thread, whichever side asks. */
    public static UUID threadId(UUID deliveryId, UUID a, UUID b) {
        String x = a.toString();
        String y = b.toString();
        String pair = x.compareTo(y) <= 0 ? x + ":" + y : y + ":" + x;
        return UUID.nameUUIDFromBytes(("parcel:" + deliveryId + ":" + pair).getBytes(StandardCharsets.UTF_8));
    }
}
