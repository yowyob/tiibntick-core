package com.yowyob.tiibntick.core.billing.templates.adapter.outbound.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.billing.templates.adapter.outbound.persistence.entity.CustomPolicyTemplateEntity;
import com.yowyob.tiibntick.core.billing.templates.adapter.outbound.persistence.mapper.PolicyTemplateMapper;
import com.yowyob.tiibntick.core.billing.templates.domain.model.PolicyOwnerType;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** One personal template with an owner type this build does not know must not make the owner's list unreadable. */
class PolicyTemplateMapperCustomOwnerTypeTest {

    private final PolicyTemplateMapper mapper = new PolicyTemplateMapper(new ObjectMapper());

    private static CustomPolicyTemplateEntity row(String ownerType) {
        return CustomPolicyTemplateEntity.builder().id(UUID.randomUUID()).ownerActorId(UUID.randomUUID().toString())
                .ownerType(ownerType).name("Mon tarif").sourceTemplateCode("TPL-BASE-STD")
                .customizedParametersJson("{}").build();
    }

    @Test
    void knownOwnerTypeIsKept() {
        assertThat(mapper.customToDomain(row("AGENCY")).getOwnerType()).isEqualTo(PolicyOwnerType.AGENCY);
    }

    @Test
    void legacyAndLowerCaseSpellingsAreRecognised() {
        assertThat(mapper.customToDomain(row("FREELANCER")).getOwnerType()).isEqualTo(PolicyOwnerType.FREELANCER_ORG);
        assertThat(mapper.customToDomain(row("freelancer_org")).getOwnerType()).isEqualTo(PolicyOwnerType.FREELANCER_ORG);
    }

    @Test
    void unknownOwnerTypeDoesNotThrow() {
        assertThat(mapper.customToDomain(row("DELIVERER")).getOwnerType()).isEqualTo(PolicyOwnerType.FREELANCER_ORG);
        assertThat(mapper.customToDomain(row(null)).getOwnerType()).isEqualTo(PolicyOwnerType.FREELANCER_ORG);
    }
}
