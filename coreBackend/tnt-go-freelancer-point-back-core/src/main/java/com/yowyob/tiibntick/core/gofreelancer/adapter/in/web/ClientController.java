package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

/**
 * The first generation of the Go client routes, retired by the audit of 2026-12-25 (GOFPM-009). Behind the paths, the
 * service created a client profile on a random actor never linked to an account and answered "success" to most writes
 * without doing anything (photo, update, suspension): a caller believed their change was recorded. No frontend or
 * backend of the platform calls these paths (checked in the five frontends and the Agency clients); every path now
 * answers {@code 410 Gone} and points to the real routes: {@code /api/v1/gofp/clients} (administration) and the account
 * routes of the Kernel for the photo. The use case and its tests stay until the service is removed in a later lot.
 */
@RestController("gofpLegacyClientController")
@RequestMapping("/api/clients")
public class ClientController {

    static final String MESSAGE = "This route has been retired; use /api/v1/gofp/clients (administration) or the "
            + "account routes of the platform.";

    private static ResponseStatusException gone() {
        return new ResponseStatusException(HttpStatus.GONE, MESSAGE);
    }

    @RequestMapping(value = {"", "/**"}, method = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT,
            RequestMethod.PATCH, RequestMethod.DELETE})
    public Mono<Void> retired() {
        return Mono.error(gone());
    }
}
