package com.yowyob.tiibntick.core.sync.domain.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Who may read a row of the change journal (decision D-362, audit LOG-018).
 *
 * <p>Every row of {@code tnt_entity_version} carries a set of <b>scope keys</b>, computed when the change is indexed from
 * the event envelope (or from the payload of a pushed offline operation); a caller reads a row when one of its own keys
 * matches, when the row is public, or when the caller is staff for that aggregate type. Key forms:
 * <ul>
 *   <li>{@code u:<id>} — a party (client, courier, claimant, reporter, mediator, owner…): the person of that id;</li>
 *   <li>{@code o:<id>} / {@code a:<id>} — the members of that organization / agency (deliveries, parcels,
 *       announcements, market objects);</li>
 *   <li>{@code s:<TYPE>:o:<id>} / {@code s:<TYPE>:a:<id>} — the <i>staff</i> of that organization / agency for that
 *       aggregate type (disputes and incidents: members who are not staff do not see them);</li>
 *   <li>{@code perm:<resource:action>} — the holders of that permission (open announcements for the couriers who may
 *       answer them);</li>
 *   <li>{@value #PUBLIC} — everybody of the tenant (relay points, traffic alerts, market listings and reviews).</li>
 * </ul>
 * A row with no key (a type the extraction knows nothing about, or a row not yet backfilled) is read by tenant-wide staff
 * only: the default is to hide, never to show.
 */
public final class SyncScopeKeys {

    public static final String PUBLIC = "*";
    private static final String PARTY = "u:";

    /** Permissions an indexed row may be gated on. */
    public static final String PERM_ANNOUNCEMENT_RESPOND = "announcement:respond";

    public static final String DISPUTE = "DISPUTE";
    public static final String INCIDENT = "INCIDENT";

    private static final Set<String> PUBLIC_TYPES = Set.of("RELAY_HUB", "GEO_ALERT", "MARKET_LISTING",
            "MARKET_PROVIDER_REVIEW");
    /** Types whose organization / agency fields mean "the staff of", not "the members of". */
    private static final Set<String> STAFF_ONLY_TYPES = Set.of(DISPUTE, INCIDENT);
    /** Types whose payload is not complete: the keys of each change are added to the earlier ones. */
    private static final Set<String> ACCUMULATING_TYPES = Set.of("PARCEL");

    private static final Set<String> PARTY_FIELDS = Set.of(
            "senderId", "courierId", "deliveryPersonId", "delivererId", "clientId", "creatorId", "claimantId",
            "respondentId", "mediatorId", "assignedMediatorId", "reportedByActorId", "userId", "actorId", "ownerId",
            "providerId", "merchantId", "buyerId", "sellerId", "requesterId", "holderId", "recipientActorId");
    private static final Set<String> ORGANIZATION_FIELDS = Set.of("organizationId", "freelancerOrgId", "orgId");
    private static final Set<String> AGENCY_FIELDS = Set.of("agencyId");
    private static final int MAX_DEPTH = 4;
    private static final int MAX_KEYS = 64;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private SyncScopeKeys() {
    }

    /** Whether the keys of a new change of this type are added to the stored ones instead of replacing them. */
    public static boolean accumulates(String aggregateType) {
        return ACCUMULATING_TYPES.contains(aggregateType);
    }

    public static String party(Object id) {
        return PARTY + id;
    }

    public static String member(String kind, Object id) {
        return kind + ":" + id;
    }

    public static String staff(String aggregateType, String kind, Object id) {
        return "s:" + aggregateType + ":" + kind + ":" + id;
    }

    public static String permission(String permission) {
        return "perm:" + permission;
    }

    /**
     * Keys of an aggregate-event envelope or of any event body.
     *
     * @param aggregateType type as stored in the journal
     * @param body          the whole record value (for an aggregate event the snapshot is in {@code payload})
     * @param writerId      who made the change, when it is a person ({@code null} otherwise)
     */
    public static List<String> keysFor(String aggregateType, JsonNode body, String writerId) {
        Set<String> keys = new LinkedHashSet<>();
        if (PUBLIC_TYPES.contains(aggregateType)) {
            keys.add(PUBLIC);
        }
        if (body != null && body.isObject()) {
            JsonNode actor = body.path("actor");
            if (actor.hasNonNull("id") && !"SYSTEM".equals(actor.path("type").asText())) {
                addUuid(keys, PARTY, actor.path("id").asText());
            }
            // the aggregate id of a profile is the person
            if ("ACTOR_PROFILE".equals(aggregateType) && body.hasNonNull("aggregateId")) {
                addUuid(keys, PARTY, body.path("aggregateId").asText());
            }
            JsonNode snapshot = body.path("payload").isObject() ? body.path("payload") : body;
            scan(aggregateType, snapshot, keys, 0);
            if (snapshot != body) {
                scan(aggregateType, body.path("details"), keys, MAX_DEPTH - 1);
            }
        }
        if (writerId != null && !writerId.isBlank() && !"system".equals(writerId)) {
            addUuid(keys, PARTY, writerId);
        }
        if ("ANNOUNCEMENT".equals(aggregateType)) {
            keys.add(permission(PERM_ANNOUNCEMENT_RESPOND));
        }
        return List.copyOf(keys);
    }

    /** Keys of a pushed offline operation: its payload (JSON text, possibly not JSON) and its author. */
    public static List<String> keysForPayload(String aggregateType, String payloadJson, String writerId) {
        JsonNode body = null;
        if (payloadJson != null && !payloadJson.isBlank()) {
            try {
                body = MAPPER.readTree(payloadJson);
            } catch (Exception notJson) {
                body = null;
            }
        }
        return keysFor(aggregateType, body, writerId);
    }

    private static void scan(String aggregateType, JsonNode node, Set<String> keys, int depth) {
        if (node == null || depth > MAX_DEPTH || keys.size() >= MAX_KEYS) {
            return;
        }
        if (node.isArray()) {
            node.forEach(child -> scan(aggregateType, child, keys, depth + 1));
            return;
        }
        if (!node.isObject()) {
            return;
        }
        boolean staffOnly = STAFF_ONLY_TYPES.contains(aggregateType);
        node.fields().forEachRemaining(entry -> {
            String name = entry.getKey();
            JsonNode value = entry.getValue();
            if (value.isTextual()) {
                String text = value.asText();
                if (PARTY_FIELDS.contains(name)) {
                    addUuid(keys, PARTY, text);
                } else if (ORGANIZATION_FIELDS.contains(name)) {
                    addUuid(keys, staffOnly ? "s:" + aggregateType + ":o:" : "o:", text);
                } else if (AGENCY_FIELDS.contains(name)) {
                    addUuid(keys, staffOnly ? "s:" + aggregateType + ":a:" : "a:", text);
                }
            } else if (value.isContainerNode()) {
                scan(aggregateType, value, keys, depth + 1);
            }
        });
    }

    private static void addUuid(Set<String> keys, String prefix, String value) {
        if (keys.size() >= MAX_KEYS) {
            return;
        }
        try {
            keys.add(prefix + UUID.fromString(value.trim()));
        } catch (IllegalArgumentException notAnId) {
            // free text or a technical id: no key
        }
    }

    /** Keys as a plain array for the database. */
    public static String[] toArray(Collection<String> keys) {
        return keys == null ? null : keys.toArray(String[]::new);
    }
}
