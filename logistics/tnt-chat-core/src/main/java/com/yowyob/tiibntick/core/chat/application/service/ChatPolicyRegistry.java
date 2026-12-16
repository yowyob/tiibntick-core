package com.yowyob.tiibntick.core.chat.application.service;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatParticipationPolicy;
import reactor.core.publisher.Mono;

import java.util.List;

/** Finds the policy of a kind of context. A context nobody registered a policy for is refused, never allowed. */
public class ChatPolicyRegistry {

    private final List<ChatParticipationPolicy> policies;

    public ChatPolicyRegistry(List<ChatParticipationPolicy> policies) {
        this.policies = List.copyOf(policies);
    }

    public Mono<ChatParticipationPolicy> forContext(String contextType) {
        return policies.stream().filter(p -> p.supports(contextType)).findFirst()
                .map(Mono::just)
                .orElseGet(() -> Mono.error(new IllegalArgumentException("Unknown chat context: " + contextType)));
    }
}
