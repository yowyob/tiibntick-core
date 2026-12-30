package com.yowyob.tiibntick.core.actor.adapter.out.user;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.actor.application.port.out.UserStandingListener;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.UUID;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Every sanction and every reinstatement by an administrator goes to the immutable journal of the platform (D-260). */
@Component
public class AdminJournalStandingListener implements UserStandingListener {

    private final ObjectProvider<IAdminActionRecorder> journal;

    public AdminJournalStandingListener(ObjectProvider<IAdminActionRecorder> journal) {
        this.journal = journal;
    }

    /**
     * The line is written BEFORE the change and is required (D-378): when the journal cannot be written the sanction is
     * refused with a 503 and nothing changes. A sanction or a lift without an administrator behind it (the end of a
     * suspension) writes nothing: the history line of the person is enough.
     */
    @Override
    public Mono<Void> beforeStandingChange(TntUser before, AccountStatus previous, AccountStatus to, String reason,
                                           Instant until, boolean immediate, UUID decidedBy) {
        IAdminActionRecorder recorder = journal.getIfAvailable();
        if (recorder == null || decidedBy == null) {
            return Mono.empty();
        }
        boolean lifted = to == AccountStatus.ACTIVE;
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("from", previous.name());
        details.put("to", to.name());
        if (until != null) {
            details.put("until", until.toString());
        }
        if (!lifted) {
            details.put("immediate", immediate);
        }
        return recorder.recordRequired(new IAdminActionRecorder.AdminAction(decidedBy,
                lifted ? "USER_LIFT" : "USER_SANCTION", "USER", before.userId().toString(), before.firstSeenTenantId(),
                reason, details));
    }

    /** Nothing after the change: the line was written before it. */
    @Override
    public Mono<Void> onStandingChanged(TntUser before, TntUser after, AccountStatus previous, boolean immediate) {
        return Mono.empty();
    }
}
