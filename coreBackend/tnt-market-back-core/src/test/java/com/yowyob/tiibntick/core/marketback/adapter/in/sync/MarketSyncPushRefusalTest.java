package com.yowyob.tiibntick.core.marketback.adapter.in.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketCampaignUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketListingUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketOrderUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMerchantContractUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageProviderReviewUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageQuoteRequestUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageServiceOfferUseCase;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import com.yowyob.tiibntick.core.sync.application.port.out.IEntityVersionRepository;
import com.yowyob.tiibntick.core.sync.application.port.out.IOfflineOperationRepository;
import com.yowyob.tiibntick.core.sync.application.port.out.ISyncEventPublisher;
import com.yowyob.tiibntick.core.sync.domain.model.OfflineOpId;
import com.yowyob.tiibntick.core.sync.domain.model.OfflineOperation;
import com.yowyob.tiibntick.core.sync.domain.model.enums.OfflineOpStatus;
import com.yowyob.tiibntick.core.sync.domain.model.enums.OfflineOpType;
import com.yowyob.tiibntick.core.sync.domain.service.ConflictResolverService;
import com.yowyob.tiibntick.core.sync.domain.service.OfflineQueueDomainService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

/**
 * The Market offline queue through the real sync queue service and the real Market applier (D-233, D-332): a refusal
 * (permission, ownership, missing verified identity) of ONE operation is reported by its operation id with a code, and the
 * operations before and after it are still applied.
 */
@DisplayName("Market /sync/push — a refused operation does not empty the rest of the queue")
class MarketSyncPushRefusalTest {

    private static final String TENANT = "tenant-A";
    private static final UUID USER = UUID.randomUUID();
    private final IManageMarketListingUseCase listings = mock(IManageMarketListingUseCase.class);
    private final IOfflineOperationRepository operations = mock(IOfflineOperationRepository.class);
    private final IEntityVersionRepository versions = mock(IEntityVersionRepository.class);
    private final ISyncEventPublisher events = mock(ISyncEventPublisher.class);

    private OfflineQueueDomainService queue() {
        ResolveCurrentUserUseCase users = mock(ResolveCurrentUserUseCase.class);
        TntSecurityContext ctx = new TntSecurityContext(USER, null, null, null, null, null, null, null, true, false, null);
        when(users.resolveCurrentContextOrAnonymous()).thenReturn(Mono.just(ctx));
        var applier = new MarketOfflineOperationApplier(listings, mock(IManageServiceOfferUseCase.class),
                mock(IManageQuoteRequestUseCase.class), mock(IManageMarketOrderUseCase.class),
                mock(IManageProviderReviewUseCase.class), mock(IManageMerchantContractUseCase.class),
                mock(IManageMarketCampaignUseCase.class), new ObjectMapper(), users);
        when(operations.save(any())).thenReturn(Mono.empty());
        when(operations.isAlreadyApplied(any())).thenReturn(Mono.just(false));
        when(versions.findCurrent(any(), any(), any())).thenReturn(Mono.empty());
        when(versions.upsert(any())).thenReturn(Mono.empty());
        when(events.publish(any())).thenReturn(Mono.empty());
        return new OfflineQueueDomainService(operations, versions,
                new ConflictResolverService(ConflictResolverService.Strategy.LWW), events, List.of(applier),
                new ObjectMapper());
    }

    private OfflineOperation delete(UUID listingId, long sequence) {
        String payload = "{\"commandName\":\"DELETE_LISTING\",\"command\":{\"id\":\"" + listingId + "\",\"tenantId\":\""
                + TENANT + "\"}}";
        return new OfflineOperation(OfflineOpId.generate(), USER.toString(), TENANT, "device1", OfflineOpType.MARKET_COMMAND,
                MarketOfflineOperationApplier.MARKET_LISTING, listingId.toString(), payload,
                LocalDateTime.now().minusMinutes(1), sequence);
    }

    @Test
    @DisplayName("IDENTITY_REQUIRED on the middle operation: rejected[] names it with its scope, the other two are applied")
    void identityRefusalOfOneOperation() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        when(listings.deleteListing(eq(a), eq(TENANT))).thenReturn(Mono.empty());
        when(listings.deleteListing(eq(b), eq(TENANT))).thenReturn(Mono.error(new IdentityRequiredException(IdentityScope.RELAY_OPS)));
        when(listings.deleteListing(eq(c), eq(TENANT))).thenReturn(Mono.empty());
        OfflineOperation first = delete(a, 1), second = delete(b, 2), third = delete(c, 3);

        var result = queue().processOperations(List.of(first, second, third), "session").block();

        assertThat(result.applied()).isEqualTo(2);
        assertThat(result.rejections()).singleElement().satisfies(r -> {
            assertThat(r.operationId()).isEqualTo(second.getId().value());
            assertThat(r.aggregateType()).isEqualTo("MARKET_LISTING");
            assertThat(r.aggregateId()).isEqualTo(b.toString());
            assertThat(r.code()).isEqualTo("IDENTITY_REQUIRED");
            assertThat(r.details()).containsEntry("scope", "RELAY_OPS");
        });
        assertThat(first.getStatus()).isEqualTo(OfflineOpStatus.APPLIED);
        assertThat(third.getStatus()).isEqualTo(OfflineOpStatus.APPLIED);
    }

    @Test
    @DisplayName("an ownership refusal and an identity refusal in the same push are both reported, each by its operation id")
    void twoRefusalsInOnePush() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        when(listings.deleteListing(eq(a), eq(TENANT))).thenReturn(Mono.error(new TntRoleException("ROLE_FORBIDDEN", "not your listing")));
        when(listings.deleteListing(eq(b), eq(TENANT))).thenReturn(Mono.empty());
        when(listings.deleteListing(eq(c), eq(TENANT))).thenReturn(Mono.error(new IdentityRequiredException(IdentityScope.DELIVERY)));
        OfflineOperation first = delete(a, 1), second = delete(b, 2), third = delete(c, 3);

        var result = queue().processOperations(List.of(first, second, third), "session").block();

        assertThat(result.applied()).isEqualTo(1);
        assertThat(result.rejections()).extracting(r -> r.operationId() + ":" + r.code())
                .containsExactly(first.getId().value() + ":ROLE_FORBIDDEN", third.getId().value() + ":IDENTITY_REQUIRED");
    }
}
