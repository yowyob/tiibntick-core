package com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest.dto.request.DisputeRequests;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** SEC-015: the free text of a dispute request has a ceiling, so an oversize text is a 400, not a database error. */
class DisputeRequestsValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void aCommentWithinTheCeilingPasses() {
        var ok = new DisputeRequests.AddCommentRequest("u1", "CLAIMANT", "x".repeat(TntInputLimits.LONG_TEXT), false);
        assertThat(validator.validate(ok)).isEmpty();
    }

    @Test
    void aCommentAboveTheCeilingIsRefusedOnTheContentField() {
        var tooLong = new DisputeRequests.AddCommentRequest("u1", "CLAIMANT", "x".repeat(TntInputLimits.LONG_TEXT + 1), false);
        assertThat(validator.validate(tooLong)).extracting(v -> v.getPropertyPath().toString())
                .containsExactly("content");
    }

    @Test
    void anOpeningDescriptionAndIdentifiersAreBounded() {
        var request = new DisputeRequests.OpenDisputeRequest("late", "DELAY", "HIGH", "c".repeat(300), "CLIENT", "r1",
                "COURIER", "m1", "p1", "TRK", "d".repeat(TntInputLimits.LONG_TEXT + 1), null, null, false);
        assertThat(validator.validate(request)).extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("claimantId", "description");
    }
}
