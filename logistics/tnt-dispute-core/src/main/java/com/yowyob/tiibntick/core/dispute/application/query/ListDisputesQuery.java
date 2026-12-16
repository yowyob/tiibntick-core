package com.yowyob.tiibntick.core.dispute.application.query;

import com.yowyob.tiibntick.core.dispute.domain.enums.DisputeCategory;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputePriority;
import com.yowyob.tiibntick.core.dispute.domain.enums.DisputeStatus;

import java.time.LocalDateTime;

/**
 * Query to retrieve a paginated, filtered list of disputes.
 * All filter fields are optional — only non-null fields are applied.
 *
 * @author MANFOUO Braun
 */
public record ListDisputesQuery(
        String tenantId,
        String requesterId,
        DisputeStatus statusFilter,
        DisputePriority priorityFilter,
        DisputeCategory categoryFilter,
        String claimantIdFilter,
        String respondentIdFilter,
        String missionIdFilter,
        LocalDateTime from,
        LocalDateTime to,
        int page,
        int size,
        boolean privileged,
        String q
) {
    /** A listing without a search text. */
    public ListDisputesQuery(String tenantId, String requesterId, DisputeStatus statusFilter,
                             DisputePriority priorityFilter, DisputeCategory categoryFilter, String claimantIdFilter,
                             String respondentIdFilter, String missionIdFilter, LocalDateTime from, LocalDateTime to,
                             int page, int size, boolean privileged) {
        this(tenantId, requesterId, statusFilter, priorityFilter, categoryFilter, claimantIdFilter,
                respondentIdFilter, missionIdFilter, from, to, page, size, privileged, null);
    }

    /**
     * The search text as a {@code LIKE} pattern (lower case, {@code %} {@code _} and the escape character escaped so
     * they are looked for as such), or {@code null} when there is no text. Searches the reference and the tracking code.
     */
    public String likePattern() {
        if (q == null || q.isBlank()) {
            return null;
        }
        return "%" + q.trim().toLowerCase(java.util.Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%")
                .replace("_", "\\_") + "%";
    }

    public ListDisputesQuery {
        if (tenantId != null && tenantId.isBlank()) {
            tenantId = null;
        }
        // No tenant = every tenant: only for a participant's own disputes (the filters then name them) or for a platform
        // administrator; never for a tenant's manager, who stays within the tenant.
        if (tenantId == null && !privileged && requesterId == null) {
            throw new IllegalArgumentException("tenantId is required");
        }
        if (q != null && q.isBlank()) q = null;
        if (page < 0) page = 0;
        if (size <= 0 || size > 100) size = 20;
    }
}
