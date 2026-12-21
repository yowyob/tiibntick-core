package com.yowyob.tiibntick.core.administration.adapter.in.web;

import com.yowyob.tiibntick.core.administration.application.service.AdminActionJournal;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Reads the immutable journal of administrator actions (spec 4 bis). There is no route to change or erase it. */
@RestController
@RequestMapping("/api/v1/admin/audit")
@Tag(name = "Administrator audit journal", description = "TNT_ADMIN: what administrators did, to what, and why")
public class AdminAuditController {

    private final AdminActionJournal journal;

    public AdminAuditController(AdminActionJournal journal) {
        this.journal = journal;
    }

    @Operation(summary = "Search the journal of administrator actions (TNT_ADMIN)",
            description = "Newest first, 200 per page at most. Every filter is optional.")
    @GetMapping
    @RequirePermission(resource = "audit-admin", action = "read")
    public Mono<List<Map<String, Object>>> search(
            @RequestParam(required = false) UUID actor, @RequestParam(required = false) String action,
            @RequestParam(required = false) String objectType, @RequestParam(required = false) String objectId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return journal.search(actor, action, objectType, objectId, from, to, page, size);
    }
}
