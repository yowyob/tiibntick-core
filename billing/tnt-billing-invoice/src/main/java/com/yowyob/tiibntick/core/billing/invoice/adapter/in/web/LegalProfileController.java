package com.yowyob.tiibntick.core.billing.invoice.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.billing.invoice.application.port.out.LegalProfileRepository;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.LegalProfile;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

/**
 * Legal profile of each country (D-381): VAT, tax-id label and invoice footer, read by the invoice and its PDF.
 * Read and change: {@code admin:settings} (platform administration), with a reason that is journaled.
 */
@RestController
@RequestMapping("/api/v1/admin/legal-profiles")
@Tag(name = "Administration", description = "Legal profile per country: VAT, tax identifier, invoice footer")
public class LegalProfileController {

    private static final Logger log = LoggerFactory.getLogger(LegalProfileController.class);

    public record ProfileBody(String countryName, String taxIdLabel, String vatName, String vatCode,
                              BigDecimal vatRatePercent, String defaultCurrency, String footerText,
                              Boolean confirmed, String reason) { }

    private final LegalProfileRepository profiles;

    public LegalProfileController(LegalProfileRepository profiles) {
        this.profiles = profiles;
    }

    @GetMapping
    @RequirePermission(resource = "admin", action = "settings")
    @Operation(summary = "The legal profiles of every country")
    public Flux<LegalProfile> list() {
        return profiles.findAll();
    }

    @PutMapping("/{countryCode}")
    @RequirePermission(resource = "admin", action = "settings")
    @Operation(summary = "Create or change the legal profile of a country (reason of at least 10 characters)")
    public Mono<LegalProfile> put(@PathVariable String countryCode, @RequestBody ProfileBody body,
                                  @Parameter(hidden = true) @CurrentUser TntUserIdentity admin) {
        if (body.reason() == null || body.reason().strip().length() < 10) {
            return Mono.error(new IllegalArgumentException("A reason of at least 10 characters is required"));
        }
        LegalProfile profile = new LegalProfile(countryCode, req(body.countryName(), "countryName"),
                req(body.taxIdLabel(), "taxIdLabel"), req(body.vatName(), "vatName"), req(body.vatCode(), "vatCode"),
                body.vatRatePercent(), req(body.defaultCurrency(), "defaultCurrency"), body.footerText(),
                Boolean.TRUE.equals(body.confirmed()));
        if (profile.isNone()) {
            return Mono.error(new IllegalArgumentException("vatCode " + LegalProfile.NO_PROFILE_CODE + " is reserved"));
        }
        return profiles.save(profile, admin.userId())
                .doOnSuccess(p -> log.info("Legal profile {} set by {}: rate={} confirmed={} reason={}",
                        p.countryCode(), admin.userId(), p.vatRatePercent(), p.confirmed(), body.reason().strip()));
    }

    private static String req(String v, String name) {
        if (v == null || v.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return v.strip();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Mono<ProblemDetail> invalid(IllegalArgumentException e) {
        return Mono.just(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()));
    }
}
