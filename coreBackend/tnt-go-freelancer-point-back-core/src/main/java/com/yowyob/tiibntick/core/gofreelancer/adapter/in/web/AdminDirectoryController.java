package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.gofreelancer.application.port.in.AdminDirectoryUseCase;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lists and details of couriers, clients and relay points for the platform administrators (D-204). The actions
 * stay on {@link AdminFreelancerController}, {@link AdminClientController} and {@link AdminRelayPointController}.
 */
@RestController
@RequestMapping("/api/v1/admin/tnt-go-freelancer")
@RequiredArgsConstructor
@RequirePermission(resource = "gofp-admin", action = "read")
public class AdminDirectoryController {

    private final AdminDirectoryUseCase directory;

    @GetMapping("/freelancers")
    public Mono<ResponseEntity<List<Map<String, Object>>>> freelancers(@RequestParam(required = false) String status,
                                                       @RequestParam(required = false) String q,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        return directory.freelancers(status, q, page, size).map(AdminDirectoryController::ok);
    }

    @GetMapping("/freelancers/{id}")
    public Mono<Map<String, Object>> freelancer(@PathVariable UUID id) {
        return directory.freelancer(id);
    }

    @GetMapping("/clients")
    public Mono<ResponseEntity<List<Map<String, Object>>>> clients(@RequestParam(required = false) String status,
                                                   @RequestParam(required = false) String q,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return directory.clients(status, q, page, size).map(AdminDirectoryController::ok);
    }

    @GetMapping("/clients/{id}")
    public Mono<Map<String, Object>> client(@PathVariable UUID id) {
        return directory.client(id);
    }

    @GetMapping("/relay-points")
    public Mono<ResponseEntity<List<Map<String, Object>>>> relayPoints(@RequestParam(required = false) String status,
                                                       @RequestParam(required = false) String q,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        return directory.relayPoints(status, q, page, size).map(AdminDirectoryController::ok);
    }

    @GetMapping("/relay-points/{id}")
    public Mono<Map<String, Object>> relayPoint(@PathVariable UUID id) {
        return directory.relayPoint(id);
    }

    /** The page as the body, the total behind the filters in {@code X-Total-Count}. */
    private static ResponseEntity<List<Map<String, Object>>> ok(AdminDirectoryUseCase.Page page) {
        return ResponseEntity.ok().header("X-Total-Count", String.valueOf(page.total())).body(page.items());
    }
}
