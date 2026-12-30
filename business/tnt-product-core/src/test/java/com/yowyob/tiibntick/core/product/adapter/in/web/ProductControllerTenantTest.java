package com.yowyob.tiibntick.core.product.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.product.application.port.in.ActivateProductUseCase;
import com.yowyob.tiibntick.core.product.application.port.in.ArchiveProductUseCase;
import com.yowyob.tiibntick.core.product.application.port.in.CreateProductUseCase;
import com.yowyob.tiibntick.core.product.application.port.in.GetProductUseCase;
import com.yowyob.tiibntick.core.product.application.port.in.ListProductsByTenantUseCase;
import com.yowyob.tiibntick.core.product.domain.model.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Audit 2026-12-25, SEC-009: a product is reached through the caller's tenant, and changed by staff only. */
@DisplayName("SEC-009 — catalogue produit : tenant et personnel")
class ProductControllerTenantTest {

    private final GetProductUseCase get = mock(GetProductUseCase.class);
    private final ActivateProductUseCase activate = mock(ActivateProductUseCase.class);
    private final ArchiveProductUseCase archive = mock(ArchiveProductUseCase.class);
    private final ProductController controller = new ProductController(
            mock(CreateProductUseCase.class), get, mock(ListProductsByTenantUseCase.class), activate, archive);
    private final UUID tenant = UUID.randomUUID();
    private final UUID productId = UUID.randomUUID();

    private TntUserIdentity who(UUID tenantId, String... permissions) {
        return new TntUserIdentity(UUID.randomUUID(), tenantId, null, null, null, Set.of(permissions), false);
    }

    private void productOf(UUID tenantId) {
        Product p = mock(Product.class);
        when(p.tenantId()).thenReturn(tenantId);
        when(get.getProduct(productId)).thenReturn(Mono.just(p));
        when(activate.activateProduct(productId)).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("lecture : le produit d'un autre tenant est introuvable (404), le sien est rendu")
    void readIsScopedToTheTenant() {
        productOf(UUID.randomUUID());
        StepVerifier.create(controller.getProduct(productId, who(tenant)))
                .expectErrorSatisfies(e -> org.assertj.core.api.Assertions.assertThat(
                        ((ResponseStatusException) e).getStatusCode().value()).isEqualTo(404))
                .verify();
        productOf(tenant);
        StepVerifier.create(controller.getProduct(productId, who(tenant))).expectNextCount(1).verifyComplete();
    }

    @Test
    @DisplayName("activation : un compte sans droit de personnel est refusé, un tenant étranger ne passe pas non plus")
    void mutationNeedsStaffInTheSameTenant() {
        productOf(tenant);
        StepVerifier.create(controller.activateProduct(productId, who(tenant)))
                .expectError(AccessDeniedException.class).verify();
        verify(activate, never()).activateProduct(any());

        productOf(UUID.randomUUID());
        StepVerifier.create(controller.activateProduct(productId, who(tenant, "billing:write")))
                .expectError(ResponseStatusException.class).verify();
        verify(activate, never()).activateProduct(any());

        productOf(tenant);
        StepVerifier.create(controller.activateProduct(productId, who(tenant, "billing:write"))).verifyComplete();
        verify(activate).activateProduct(productId);
    }
}
