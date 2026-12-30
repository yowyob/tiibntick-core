package com.yowyob.tiibntick.core.auth.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.auth.adapter.in.web.ReactiveSecurityContextExtractor;
import com.yowyob.tiibntick.core.auth.adapter.in.web.TenantPathGuardWebFilter;
import com.yowyob.tiibntick.core.auth.adapter.out.kernel.NoOpYowAuthTntAdapter;
import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.auth.application.port.in.ValidateTokenUseCase;
import com.yowyob.tiibntick.core.auth.application.port.out.IYowAuthTntAdapter;
import com.yowyob.tiibntick.core.auth.application.service.KernelPublicKeyProvider;
import com.yowyob.tiibntick.core.auth.application.service.TntJwtValidator;
import com.yowyob.tiibntick.core.auth.application.service.TntSecurityContextService;
import com.yowyob.tiibntick.common.session.AuthenticatedSessionPublisher;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Spring Boot auto-configuration for tnt-auth-core.
 *
 * <p>Scope narrowed 2026-07-09: the platform-gateway surface (client registry, API-key
 * filter, Bloc A/B/C proxy controllers and their Kernel-auth gateway beans) moved to
 * {@code tnt-platform-gateway-core} — see
 * {@code docs/auth/platform-client-management-design.md} §2.0. This module is back to
 * its original, narrower job: translating a Kernel-issued JWT into {@code TntSecurityContext}.
 *
 * @author MANFOUO Braun
 */
@AutoConfiguration
@EnableConfigurationProperties({TntAuthProperties.class, TntUserGateProperties.class})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
@Import(TntWebFluxConfiguration.class)
public class TntAuthAutoConfiguration {

    /**
     * No-op fallback adapter, registered ONLY when no other {@link IYowAuthTntAdapter} exists. tnt-actor-core's
     * real implementation is component-scanned before the auto-configurations are evaluated, so it is already
     * defined here and this fallback steps aside (audit IDF-022: an unconditional {@code @Primary} used to mask the
     * real adapter and left the actor and agency of the context empty without any error).
     */
    @Bean
    @ConditionalOnMissingBean(IYowAuthTntAdapter.class)
    public NoOpYowAuthTntAdapter noOpYowAuthTntAdapter() {
        return new NoOpYowAuthTntAdapter();
    }

    /**
     * Dedicated ObjectMapper for tnt-auth-core to avoid ambiguity
     * when multiple ObjectMapper beans exist in the context.
     */
    @Bean("tntAuthObjectMapper")
    @ConditionalOnMissingBean(name = "tntAuthObjectMapper")
    public ObjectMapper tntAuthObjectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }

    @Bean
    @ConditionalOnMissingBean(KernelPublicKeyProvider.class)
    public KernelPublicKeyProvider kernelPublicKeyProvider(
            WebClient kernelWebClient,
            @Qualifier("tntAuthObjectMapper") ObjectMapper objectMapper) {
        return new KernelPublicKeyProvider(kernelWebClient, objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean(TntJwtValidator.class)
    public TntJwtValidator tntJwtValidator(KernelPublicKeyProvider publicKeyProvider) {
        return new TntJwtValidator(publicKeyProvider);
    }

    @Bean
    @ConditionalOnMissingBean({ResolveCurrentUserUseCase.class, ValidateTokenUseCase.class})
    public TntSecurityContextService tntSecurityContextService(
            TntJwtValidator jwtValidator,
            IYowAuthTntAdapter yowAuthTntAdapter) {
        return new TntSecurityContextService(jwtValidator, yowAuthTntAdapter);
    }

    /**
     * Programmatic reactive helper — inject in services instead of using
     * ReactiveSecurityContextHolder directly.
     */
    @Bean
    @ConditionalOnMissingBean(ReactiveSecurityContextExtractor.class)
    public ReactiveSecurityContextExtractor reactiveSecurityContextExtractor(
            ResolveCurrentUserUseCase resolveCurrentUserUseCase) {
        return new ReactiveSecurityContextExtractor(resolveCurrentUserUseCase);
    }

    /**
     * Fans "token issued" / "profile created" events out to the session listeners provided by
     * higher-layer modules (e.g. the wallet auto-provisioning). Listeners are resolved lazily.
     */
    @Bean
    @ConditionalOnMissingBean(AuthenticatedSessionPublisher.class)
    public AuthenticatedSessionPublisher authenticatedSessionPublisher(
            ObjectProvider<com.yowyob.tiibntick.common.session.AuthenticatedSessionListener> listeners) {
        return new AuthenticatedSessionPublisher(() -> listeners.orderedStream().toList());
    }

    /** Refuses {@code /api/v1/tenants/{tenantId}/...} when the URL tenant is not the caller's tenant. */
    @Bean
    @ConditionalOnMissingBean(TenantPathGuardWebFilter.class)
    public TenantPathGuardWebFilter tenantPathGuardWebFilter(ResolveCurrentUserUseCase resolveCurrentUserUseCase) {
        return new TenantPathGuardWebFilter(resolveCurrentUserUseCase);
    }

    /**
     * Records people in the registry and applies their standing (D-257). Created only when a registry implementation
     * ({@code ITntAccountDirectory}, from {@code tnt-actor-core}) exists: without it nothing is recorded nor refused.
     */
    @Bean
    @org.springframework.boot.autoconfigure.condition.ConditionalOnBean(
            com.yowyob.tiibntick.core.auth.application.port.out.ITntAccountDirectory.class)
    @ConditionalOnMissingBean(com.yowyob.tiibntick.core.auth.adapter.in.web.AccountGateWebFilter.class)
    public com.yowyob.tiibntick.core.auth.adapter.in.web.AccountGateWebFilter accountGateWebFilter(
            com.yowyob.tiibntick.core.auth.application.port.out.ITntAccountDirectory directory,
            TntUserGateProperties properties,
            org.springframework.beans.factory.ObjectProvider<com.yowyob.tiibntick.core.auth.application.port.out.IAccountGateMode> modeSource) {
        return new com.yowyob.tiibntick.core.auth.adapter.in.web.AccountGateWebFilter(directory, properties,
                modeSource.getIfAvailable());
    }
}
