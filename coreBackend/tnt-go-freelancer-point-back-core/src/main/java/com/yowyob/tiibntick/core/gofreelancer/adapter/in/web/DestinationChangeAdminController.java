package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DestinationChangeRequestStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DestinationChangeRequest;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.Set;

/**
 * The administrator's read-only view of the requests to change where a parcel goes (D-342): pending, accepted, refused,
 * lapsed or cancelled, newest first. Nothing can be changed here: the money side is decided in the supplements list.
 * Permission {@code parcel-supplement:manage}, granted to no role: platform administrator only.
 */
@RestController
@RequestMapping("/api/v1/admin/destination-changes")
@RequiredArgsConstructor
public class DestinationChangeAdminController {

    private static final Set<String> STATUSES = Set.of("PENDING", "ACCEPTED", "REFUSED", "EXPIRED", "CANCELLED");

    private final DestinationChangeRequestStore requests;

    @GetMapping
    @RequirePermission(resource = "parcel-supplement", action = "manage")
    public Flux<DestinationChangeRequest> list(@RequestParam(required = false) String status,
                                               @RequestParam(defaultValue = "50") int limit,
                                               @RequestParam(defaultValue = "0") long offset) {
        String wanted = status == null || status.isBlank() ? null : status.strip().toUpperCase();
        if (wanted != null && !STATUSES.contains(wanted)) {
            return Flux.error(new CodedStatusException(HttpStatus.BAD_REQUEST, "STATUS_INVALID",
                    "status is one of " + STATUSES));
        }
        return requests.findRecent(wanted, Math.max(1, Math.min(limit, 200)), Math.max(0, offset));
    }
}
