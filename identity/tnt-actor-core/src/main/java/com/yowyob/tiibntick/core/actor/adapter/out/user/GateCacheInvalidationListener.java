package com.yowyob.tiibntick.core.actor.adapter.out.user;

import com.yowyob.tiibntick.core.actor.application.port.out.UserStandingListener;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.auth.adapter.in.web.AccountGateWebFilter;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** A sanction or a lifting takes effect at once on this instance instead of after the 60 s cache (D-257 Q3b). */
@Component
public class GateCacheInvalidationListener implements UserStandingListener {

    private final ObjectProvider<AccountGateWebFilter> gate;

    public GateCacheInvalidationListener(ObjectProvider<AccountGateWebFilter> gate) {
        this.gate = gate;
    }

    @Override
    public Mono<Void> onStandingChanged(TntUser before, TntUser after, AccountStatus previous, boolean immediate) {
        return Mono.fromRunnable(() -> gate.ifAvailable(g -> g.invalidate(after.userId())));
    }
}
