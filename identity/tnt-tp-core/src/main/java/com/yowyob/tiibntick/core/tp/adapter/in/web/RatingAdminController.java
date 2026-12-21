package com.yowyob.tiibntick.core.tp.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.tp.application.service.RatingModerationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/** Moderation of ratings by the platform administrators (spec 7.4 L10). */
@RestController
@RequestMapping("/api/v1/admin/ratings")
@Tag(name = "Rating moderation", description = "TNT_ADMIN: look at and remove an abusive rating")
@SecurityRequirement(name = "bearerAuth")
public class RatingAdminController {

    private final RatingModerationService moderation;

    public RatingAdminController(RatingModerationService moderation) {
        this.moderation = moderation;
    }

    @Operation(summary = "A rating of any tenant (TNT_ADMIN)")
    @GetMapping("/{id}")
    @RequirePermission(resource = "rating-admin", action = "read")
    public Mono<Map<String, Object>> get(@PathVariable UUID id) {
        return moderation.get(id);
    }

    @Operation(summary = "Remove an abusive rating (TNT_ADMIN)",
            description = "The rating is kept but no longer counts; the average of the rated profile is recomputed. "
                    + "The reason is mandatory and journaled. 409 when already removed.")
    @DeleteMapping("/{id}")
    @RequirePermission(resource = "rating-admin", action = "manage")
    public Mono<Map<String, Object>> remove(@PathVariable UUID id, @RequestParam String reason,
                                            @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        return moderation.remove(id, admin.userId(), reason);
    }
}
