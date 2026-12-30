package com.yowyob.tiibntick.core.product.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.common.vo.Money;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.product.application.port.in.*;
import com.yowyob.tiibntick.core.product.domain.model.LogisticsProfile;
import com.yowyob.tiibntick.core.product.domain.model.Product;
import com.yowyob.tiibntick.core.product.domain.model.ProductType;
import com.yowyob.tiibntick.core.product.domain.model.UnitOfMeasure;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller for TiiBnTick logistics product catalog management.
 * Path aligned with Kernel Core's {@code /api/products} convention.
 *
 * @author MANFOUO Braun
 */
@Tag(name = "Products", description = "TiiBnTick logistics product catalog management")
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ProductController {

    private final CreateProductUseCase createProductUseCase;
    private final GetProductUseCase getProductUseCase;
    private final ListProductsByTenantUseCase listProductsUseCase;
    private final ActivateProductUseCase activateProductUseCase;
    private final ArchiveProductUseCase archiveProductUseCase;

    @Operation(summary = "List products for a tenant")
    @GetMapping
    public Flux<Product> listProducts(@Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return listProductsUseCase.listProductsByTenant(currentUser.tenantId());
    }

    @Operation(summary = "Create a new logistics product")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public Mono<Product> createProduct(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @Valid @RequestBody CreateProductRequest body) {
        if (!isCatalogueStaff(currentUser)) {
            return Mono.error(new org.springframework.security.access.AccessDeniedException(
                    "The catalogue is changed by the staff of an organisation"));
        }
        UUID catalogProductId = body.catalogProductId() != null
                ? UUID.fromString(body.catalogProductId()) : null;
        Money basePrice = Money.of(BigDecimal.valueOf(body.basePriceAmount()), body.basePriceCurrency());
        CreateProductCommand cmd = new CreateProductCommand(
                currentUser.tenantId(), catalogProductId,
                body.sku(), body.name(), body.description(),
                body.categoryId() != null ? UUID.fromString(body.categoryId()) : null,
                ProductType.valueOf(body.type()),
                basePrice,
                UnitOfMeasure.valueOf(body.unit()),
                body.weightKg(), null, LogisticsProfile.standard(),
                body.tags() != null ? body.tags() : List.of(),
                body.attributes() != null ? body.attributes() : Map.of());
        return createProductUseCase.createProduct(cmd);
    }

    @Operation(summary = "Search products by name or SKU prefix")
    @GetMapping("/search")
    public Flux<Product> search(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String sku,
            @RequestParam(required = false) String type) {
        // Delegate to list + filter; a dedicated search use case can replace this later
        return listProductsUseCase.listProductsByTenant(currentUser.tenantId())
                .filter(p -> name == null || p.name().toLowerCase().contains(name.toLowerCase()))
                .filter(p -> sku == null || p.sku().startsWith(sku.toUpperCase()))
                .filter(p -> type == null || p.type().name().equalsIgnoreCase(type));
    }

    /**
     * Audit 2026-12-25 (SEC-009): a product is reached through the caller's tenant only (404 otherwise, never a hint
     * that it exists elsewhere), and the catalogue is changed by the staff of an organisation (a client is not).
     */
    private Mono<Product> ownedProduct(UUID productId, TntUserIdentity caller) {
        return getProductUseCase.getProduct(productId)
                .filter(p -> caller != null && caller.tenantId() != null && caller.tenantId().equals(p.tenantId()))
                .switchIfEmpty(Mono.error(new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product not found")));
    }

    private static boolean isCatalogueStaff(TntUserIdentity caller) {
        return caller != null && (caller.permissions().contains("billing:write")
                || caller.permissions().contains("delivery-admin:manage"));
    }

    private Mono<Void> changeIfStaff(UUID productId, TntUserIdentity caller,
                                     java.util.function.Function<UUID, Mono<Void>> change) {
        if (!isCatalogueStaff(caller)) {
            return Mono.error(new org.springframework.security.access.AccessDeniedException(
                    "The catalogue is changed by the staff of an organisation"));
        }
        return ownedProduct(productId, caller).then(Mono.defer(() -> change.apply(productId)));
    }

    @Operation(summary = "Get product by ID")
    @GetMapping("/{productId}")
    public Mono<Product> getProduct(@PathVariable UUID productId,
                                    @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return ownedProduct(productId, currentUser);
    }

    @Operation(summary = "Activate a product (DRAFT → ACTIVE)")
    @PostMapping("/{productId}/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public Mono<Void> activateProduct(@PathVariable UUID productId,
                                      @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return changeIfStaff(productId, currentUser, activateProductUseCase::activateProduct);
    }

    @Operation(summary = "Archive a product (→ ARCHIVED)")
    @PostMapping("/{productId}/archive")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public Mono<Void> archiveProduct(@PathVariable UUID productId,
                                     @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return changeIfStaff(productId, currentUser, archiveProductUseCase::archiveProduct);
    }

    @Operation(summary = "Delete (archive) a product")
    @DeleteMapping("/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public Mono<Void> deleteProduct(@PathVariable UUID productId,
                                    @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return changeIfStaff(productId, currentUser, archiveProductUseCase::archiveProduct);
    }

    // ── Request DTOs ─────────────────────────────────────────────────────────

    public record CreateProductRequest(
            @Size(max = TntInputLimits.MEDIUM_TEXT) String sku,
            @Size(max = TntInputLimits.SHORT_TEXT) String name,
            @Size(max = TntInputLimits.LONG_TEXT) String description,
            @Size(max = TntInputLimits.SHORT_TEXT) String categoryId,
            @Size(max = TntInputLimits.SHORT_TEXT) String catalogProductId,
            @Size(max = TntInputLimits.SHORT_TEXT) String type,
            Double basePriceAmount,
            @Size(max = TntInputLimits.SHORT_TEXT) String basePriceCurrency,
            @Size(max = TntInputLimits.SHORT_TEXT) String unit,
            Double weightKg,
            List<String> tags,
            Map<String, String> attributes
    ) {}
}
