package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.ContactDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.ContactUseCase;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.SelfOrAdmin;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST adapter for user contacts.
 *
 * @author MANFOUO BRAUN
 */
@RestController
@RequestMapping("/api/v1/contacts")
@RequiredArgsConstructor
public class ContactController {

    private final ContactUseCase contactUseCase;

    /** Audit 2026-12-25 (F1): a contact book is its owner's; the owner is always read from the token. */
    @GetMapping("/user/{userId}")
    public Flux<ContactDTO> getContactsByUserId(
            @PathVariable UUID userId,
            @RequestParam(required = false) String search,
            @CurrentUser(required = false) TntSecurityContext ctx) {
        return SelfOrAdmin.run(userId, ctx, () -> Mono.just(userId))
                .flatMapMany(id -> search != null && !search.isBlank()
                        ? contactUseCase.searchContacts(id, search)
                        : contactUseCase.getContactsByUserId(id));
    }

    @GetMapping("/{id}")
    public Mono<ContactDTO> getContactById(@PathVariable UUID id,
                                           @CurrentUser(required = false) TntSecurityContext ctx) {
        return owned(id, ctx);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ContactDTO> createContact(@Valid @RequestBody ContactDTO request,
                                          @CurrentUser(required = false) TntSecurityContext ctx) {
        UUID caller = SelfOrAdmin.callerId(ctx);
        if (caller == null) {
            return Mono.error(new AccessDeniedException("An authenticated user is required"));
        }
        // the book is the caller's: the owner of the body is ignored (an administrator may name another owner)
        if (!SelfOrAdmin.isAdmin(ctx) || request.getUserId() == null) {
            request.setUserId(caller);
        }
        return contactUseCase.createContact(request);
    }

    @PutMapping("/{id}")
    public Mono<ContactDTO> updateContact(@PathVariable UUID id, @Valid @RequestBody ContactDTO request,
                                          @CurrentUser(required = false) TntSecurityContext ctx) {
        return owned(id, ctx).then(Mono.defer(() -> contactUseCase.updateContact(id, request)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteContact(@PathVariable UUID id, @CurrentUser(required = false) TntSecurityContext ctx) {
        return owned(id, ctx).then(Mono.defer(() -> contactUseCase.deleteContact(id)));
    }

    /** The contact, when it is in the caller's book (or the caller is an administrator); 404 when unknown, 403 otherwise. */
    private Mono<ContactDTO> owned(UUID id, TntSecurityContext ctx) {
        return contactUseCase.getContactById(id)
                .switchIfEmpty(Mono.error(new IllegalArgumentException("Contact not found: " + id)))
                .flatMap(c -> SelfOrAdmin.run(c.getUserId(), ctx, () -> Mono.just(c)));
    }
}
