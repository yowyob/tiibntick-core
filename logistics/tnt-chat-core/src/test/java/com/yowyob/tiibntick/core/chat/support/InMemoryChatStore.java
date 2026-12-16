package com.yowyob.tiibntick.core.chat.support;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatStore;
import com.yowyob.tiibntick.core.chat.domain.model.Attachment;
import com.yowyob.tiibntick.core.chat.domain.model.Conversation;
import com.yowyob.tiibntick.core.chat.domain.model.ConversationStatus;
import com.yowyob.tiibntick.core.chat.domain.model.Message;
import com.yowyob.tiibntick.core.chat.domain.model.MessageReport;
import com.yowyob.tiibntick.core.chat.domain.model.ParticipantRef;
import org.springframework.dao.DuplicateKeyException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/** In-memory {@link ChatStore} for the unit tests: same observable behaviour as the Postgres one. */
public class InMemoryChatStore implements ChatStore {

    public final Map<UUID, Conversation> conversations = new LinkedHashMap<>();
    public final Map<UUID, Message> messages = new LinkedHashMap<>();
    public final Map<UUID, MessageReport> reports = new LinkedHashMap<>();
    public final Map<UUID, Attachment> attachments = new LinkedHashMap<>();
    /** conversation -> user -> role */
    public final Map<UUID, Map<UUID, String>> participants = new HashMap<>();
    public final Map<UUID, Set<UUID>> muted = new HashMap<>();
    public final Map<UUID, Set<UUID>> archived = new HashMap<>();
    /** message -> user -> emojis */
    public final Map<UUID, Map<UUID, Set<String>>> reactions = new HashMap<>();
    public final Set<List<UUID>> blocks = new HashSet<>();

    @Override
    public Mono<Conversation> findOrCreate(String ct, UUID cid, UUID tid, Collection<ParticipantRef> ps) {
        Conversation c = conversations.values().stream().filter(x -> x.contextType().equals(ct)
                && x.contextId().equals(cid) && x.threadId().equals(tid)).findFirst().orElseGet(() -> {
            Conversation n = new Conversation(UUID.randomUUID(), ct, cid, tid, ConversationStatus.OPEN,
                    Instant.now(), null, null);
            conversations.put(n.id(), n);
            return n;
        });
        ps.forEach(p -> participants.computeIfAbsent(c.id(), k -> new HashMap<>()).putIfAbsent(p.userId(), p.role()));
        return Mono.just(c);
    }

    @Override
    public Mono<Conversation> find(String ct, UUID cid, UUID tid) {
        return Mono.justOrEmpty(conversations.values().stream().filter(x -> x.contextType().equals(ct)
                && x.contextId().equals(cid) && x.threadId().equals(tid)).findFirst());
    }

    @Override
    public Mono<Conversation> findById(UUID id) {
        return Mono.justOrEmpty(conversations.get(id));
    }

    @Override
    public Mono<Message> saveMessage(Message m) {
        messages.put(m.id(), m);
        Conversation c = conversations.get(m.conversationId());
        conversations.put(c.id(), new Conversation(c.id(), c.contextType(), c.contextId(), c.threadId(), c.status(),
                c.createdAt(), c.closedAt(), m.createdAt()));
        return Mono.just(m);
    }

    @Override
    public Mono<Message> findMessage(UUID id) {
        return Mono.justOrEmpty(messages.get(id));
    }

    private List<Message> sorted(UUID conversationId) {
        return messages.values().stream().filter(m -> m.conversationId().equals(conversationId))
                .sorted(Comparator.comparing(Message::createdAt)).toList();
    }

    @Override
    public Flux<Message> messages(UUID conversationId) {
        return Flux.fromIterable(sorted(conversationId));
    }

    @Override
    public Flux<Message> messagesPage(UUID conversationId, Instant before, int limit, String q) {
        List<Message> matching = sorted(conversationId).stream()
                .filter(m -> before == null || m.createdAt().isBefore(before))
                .filter(m -> q == null || q.isBlank() || m.content().toLowerCase(Locale.ROOT)
                        .contains(q.strip().toLowerCase(Locale.ROOT))).toList();
        return Flux.fromIterable(matching.subList(Math.max(0, matching.size() - limit), matching.size()));
    }

    @Override
    public Flux<Message> pinned(UUID conversationId) {
        return Flux.fromIterable(sorted(conversationId).stream().filter(m -> m.isPinned() && !m.isRemoved()).toList());
    }

    @Override
    public Mono<Message> lastMessage(UUID conversationId) {
        List<Message> l = sorted(conversationId);
        return l.isEmpty() ? Mono.empty() : Mono.just(l.get(l.size() - 1));
    }

    @Override
    public Mono<Long> countSentSince(UUID conversationId, UUID senderId, Instant since) {
        return Mono.just(messages.values().stream().filter(m -> m.conversationId().equals(conversationId)
                && m.senderId().equals(senderId) && !m.createdAt().isBefore(since)).count());
    }

    @Override
    public Mono<Long> markRead(UUID conversationId, UUID reader, Instant at) {
        long[] n = {0};
        new ArrayList<>(messages.values()).forEach(m -> {
            if (m.conversationId().equals(conversationId) && !m.senderId().equals(reader) && m.readAt() == null) {
                messages.put(m.id(), new Message(m.id(), m.conversationId(), m.senderId(), m.senderRole(),
                        m.content(), m.createdAt(), at, m.removedAt(), m.kind(), m.replyToId(), m.editedAt(),
                        m.pinnedAt()));
                n[0]++;
            }
        });
        return Mono.just(n[0]);
    }

    @Override
    public Mono<Long> unread(UUID conversationId, UUID reader) {
        return Mono.just(messages.values().stream().filter(m -> m.conversationId().equals(conversationId)
                && !m.senderId().equals(reader) && m.readAt() == null).count());
    }

    @Override
    public Mono<Boolean> edit(UUID id, String content, Instant at) {
        Message m = messages.get(id);
        if (m == null || m.isRemoved()) {
            return Mono.just(false);
        }
        messages.put(id, m.withContent(content, at));
        return Mono.just(true);
    }

    @Override
    public Mono<Boolean> markRemoved(UUID id, UUID by, Instant at) {
        Message m = messages.get(id);
        if (m == null || m.isRemoved()) {
            return Mono.just(false);
        }
        messages.put(id, m.removed(at));
        return Mono.just(true);
    }

    @Override
    public Mono<Boolean> setPinned(UUID id, UUID by, boolean pinned, Instant at) {
        Message m = messages.get(id);
        if (m == null || m.isRemoved()) {
            return Mono.just(false);
        }
        messages.put(id, new Message(m.id(), m.conversationId(), m.senderId(), m.senderRole(), m.content(),
                m.createdAt(), m.readAt(), m.removedAt(), m.kind(), m.replyToId(), m.editedAt(), pinned ? at : null));
        return Mono.just(true);
    }

    @Override
    public Mono<Void> saveAttachments(Collection<Attachment> list) {
        list.forEach(a -> attachments.put(a.id(), a));
        return Mono.empty();
    }

    @Override
    public Mono<Map<UUID, List<Attachment>>> attachmentsOf(Collection<UUID> ids) {
        return Mono.just(attachments.values().stream().filter(a -> ids.contains(a.messageId()))
                .collect(Collectors.groupingBy(Attachment::messageId)));
    }

    @Override
    public Mono<Boolean> toggleReaction(UUID messageId, UUID userId, String emoji) {
        Set<String> mine = reactions.computeIfAbsent(messageId, k -> new HashMap<>())
                .computeIfAbsent(userId, k -> new HashSet<>());
        return Mono.just(mine.add(emoji) || !mine.remove(emoji));
    }

    @Override
    public Mono<Map<UUID, Map<String, Long>>> reactionCounts(Collection<UUID> ids) {
        Map<UUID, Map<String, Long>> out = new HashMap<>();
        ids.forEach(id -> reactions.getOrDefault(id, Map.of()).values().forEach(set -> set.forEach(e ->
                out.computeIfAbsent(id, k -> new TreeMap<>()).merge(e, 1L, Long::sum))));
        return Mono.just(out);
    }

    @Override
    public Mono<Boolean> isParticipant(UUID conversationId, UUID userId) {
        return Mono.just(participants.getOrDefault(conversationId, Map.of()).containsKey(userId));
    }

    @Override
    public Flux<ParticipantRef> participants(UUID conversationId) {
        return Flux.fromIterable(participants.getOrDefault(conversationId, Map.of()).entrySet().stream()
                .map(e -> new ParticipantRef(e.getKey(), e.getValue())).toList());
    }

    @Override
    public Mono<Void> setMuted(UUID conversationId, UUID userId, boolean m) {
        Set<UUID> set = muted.computeIfAbsent(conversationId, k -> new HashSet<>());
        if (m) {
            set.add(userId);
        } else {
            set.remove(userId);
        }
        return Mono.empty();
    }

    @Override
    public Mono<Void> setArchived(UUID conversationId, UUID userId, boolean a) {
        Set<UUID> set = archived.computeIfAbsent(conversationId, k -> new HashSet<>());
        if (a) {
            set.add(userId);
        } else {
            set.remove(userId);
        }
        return Mono.empty();
    }

    @Override
    public Mono<Set<UUID>> mutedBy(UUID conversationId) {
        return Mono.just(muted.getOrDefault(conversationId, Set.of()));
    }

    @Override
    public Mono<Void> block(UUID blocker, UUID blocked) {
        blocks.add(List.of(blocker, blocked));
        return Mono.empty();
    }

    @Override
    public Mono<Void> unblock(UUID blocker, UUID blocked) {
        blocks.remove(List.of(blocker, blocked));
        return Mono.empty();
    }

    @Override
    public Mono<Boolean> blockedByAny(UUID sender, Collection<UUID> others) {
        return Mono.just(others.stream().anyMatch(o -> blocks.contains(List.of(o, sender))));
    }

    @Override
    public Flux<UUID> blockedBy(UUID blocker) {
        return Flux.fromIterable(blocks.stream().filter(b -> b.get(0).equals(blocker)).map(b -> b.get(1)).toList());
    }

    @Override
    public Mono<Boolean> setStatus(UUID id, boolean open, Instant at) {
        Conversation c = conversations.get(id);
        conversations.put(id, new Conversation(c.id(), c.contextType(), c.contextId(), c.threadId(),
                open ? ConversationStatus.OPEN : ConversationStatus.CLOSED, c.createdAt(), open ? null : at,
                c.lastMessageAt()));
        return Mono.just(true);
    }

    private List<Conversation> mine(UUID userId, Boolean arch) {
        return conversations.values().stream()
                .filter(c -> participants.getOrDefault(c.id(), Map.of()).containsKey(userId))
                .filter(c -> arch == null || archived.getOrDefault(c.id(), Set.of()).contains(userId) == arch)
                .toList();
    }

    @Override
    public Flux<Conversation> inbox(UUID userId, Boolean arch, int page, int size) {
        return Flux.fromIterable(mine(userId, arch).stream()
                .sorted(Comparator.comparing((Conversation c) -> c.lastMessageAt() != null ? c.lastMessageAt()
                        : c.createdAt()).reversed()).skip((long) page * size).limit(size).toList());
    }

    @Override
    public Mono<Long> inboxCount(UUID userId, Boolean arch) {
        return Mono.just((long) mine(userId, arch).size());
    }

    @Override
    public Mono<Long> totalUnread(UUID userId) {
        return Mono.just(mine(userId, null).stream().mapToLong(c -> messages.values().stream()
                .filter(m -> m.conversationId().equals(c.id()) && !m.senderId().equals(userId)
                        && m.readAt() == null && !m.isRemoved()).count()).sum());
    }

    @Override
    public Mono<MessageReport> saveReport(MessageReport r) {
        if (reports.values().stream().anyMatch(x -> x.messageId().equals(r.messageId())
                && x.reporterId().equals(r.reporterId()))) {
            return Mono.error(new DuplicateKeyException("duplicate report"));
        }
        reports.put(r.id(), r);
        return Mono.just(r);
    }

    @Override
    public Mono<Optional<MessageReport>> findReport(UUID id) {
        return Mono.just(Optional.ofNullable(reports.get(id)));
    }

    @Override
    public Mono<Boolean> resolveReport(UUID id, String status, UUID by, String resolution, Instant at) {
        MessageReport r = reports.get(id);
        if (r == null || !MessageReport.OPEN.equals(r.status())) {
            return Mono.just(false);
        }
        reports.put(id, new MessageReport(r.id(), r.messageId(), r.reporterId(), r.reason(), status, r.createdAt(),
                at, by, resolution));
        return Mono.just(true);
    }

    @Override
    public Mono<List<UUID>> reportedMessages(UUID conversationId) {
        return Mono.just(reports.values().stream().filter(r -> MessageReport.OPEN.equals(r.status()))
                .map(MessageReport::messageId)
                .filter(id -> messages.get(id) != null && messages.get(id).conversationId().equals(conversationId))
                .distinct().toList());
    }
}
