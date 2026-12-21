package com.yowyob.tiibntick.core.delivery.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryAnnouncementUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.MarketAdminUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Platform administration of the announcements of every tenant (TNT_ADMIN): an announcement belongs to the
 * market, not to an organisation, so the administrator reads and cancels it whatever its tenant (D-204).
 */
@RestController
@RequestMapping("/api/v1/admin/announcements")
@Tag(name = "Announcement administration", description = "TNT_ADMIN actions on announcements of any tenant")
public class AnnouncementAdminController {

    private final MarketAdminUseCase market;
    private final DeliveryAnnouncementUseCase announcements;

    public AnnouncementAdminController(MarketAdminUseCase market, DeliveryAnnouncementUseCase announcements) {
        this.market = market;
        this.announcements = announcements;
    }

    @Operation(summary = "Announcements of every tenant (TNT_ADMIN)",
            description = "Newest first, 100 per page at most, X-Total-Count = total behind the filters. Every filter "
                    + "is optional; q searches the title and the cities.")
    @GetMapping
    @RequirePermission(resource = "announcement-admin", action = "read")
    public Mono<ResponseEntity<List<Map<String, Object>>>> list(@RequestParam(required = false) String status,
                                                @RequestParam(required = false) UUID tenantId,
                                                @RequestParam(required = false) UUID clientId,
                                                @RequestParam(required = false) String q,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return market.announcements(status, tenantId, clientId, q, page, size).map(AdminPages::ok);
    }

    @Operation(summary = "One announcement of any tenant (TNT_ADMIN)")
    @GetMapping("/{announcementId}")
    @RequirePermission(resource = "announcement-admin", action = "read")
    public Mono<Map<String, Object>> get(@PathVariable UUID announcementId) {
        return market.announcement(announcementId);
    }

    @Operation(summary = "Cancel an announcement of any tenant (TNT_ADMIN)",
            description = "Same state rules as the client cancel route. The reason is mandatory; the administrator "
                    + "and the announcement's tenant are audited.")
    @PostMapping("/{announcementId}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequirePermission(resource = "announcement-admin", action = "manage")
    public Mono<Void> cancel(@PathVariable UUID announcementId,
                             @Parameter(hidden = true) @CurrentUser TntUserIdentity admin,
                             @RequestParam String reason) {
        return announcements.cancelAnnouncementAsPlatformAdmin(announcementId, admin.userId(), reason);
    }
}
