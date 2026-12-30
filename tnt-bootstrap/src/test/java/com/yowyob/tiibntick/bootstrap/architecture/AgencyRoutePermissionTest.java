package com.yowyob.tiibntick.bootstrap.architecture;

import com.yowyob.tiibntick.core.agency.analytics.adapter.in.web.AnalyticsController;
import com.yowyob.tiibntick.core.agency.assignment.adapter.in.web.TrackingController;
import com.yowyob.tiibntick.core.agency.billing.adapter.in.web.BillingController;
import com.yowyob.tiibntick.core.agency.commission.adapter.in.web.CommissionController;
import com.yowyob.tiibntick.core.agency.compliance.adapter.in.web.ComplianceController;
import com.yowyob.tiibntick.core.agency.intake.adapter.in.web.IntakeController;
import com.yowyob.tiibntick.core.agency.org.hubops.adapter.in.web.HubHandoffController;
import com.yowyob.tiibntick.core.agency.org.hubops.adapter.in.web.HubParcelController;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * D-363 (LMA-021, LMA-022): every route of the Agency compliance, analytics, billing, tracking, intake, relay point and
 * commission controllers declares the permission it requires. The roles aspect then answers 403 to a token that lacks
 * it (the aspect itself is tested in tnt-roles-core); the membership of the agency is tested in AgencyAccessGuardTest.
 */
@DisplayName("D-363 — every Agency route declares a permission")
class AgencyRoutePermissionTest {

    private static final List<Class<?>> CONTROLLERS = List.of(
            ComplianceController.class, AnalyticsController.class, BillingController.class, TrackingController.class,
            IntakeController.class, HubParcelController.class, HubHandoffController.class, CommissionController.class);

    /** Public by design: a client follows his request with the reference he was given. */
    private static final Set<String> PUBLIC_BY_DESIGN = Set.of("IntakeController.getByReference");

    private static boolean isRoute(Method m) {
        return m.isAnnotationPresent(GetMapping.class) || m.isAnnotationPresent(PostMapping.class)
                || m.isAnnotationPresent(PatchMapping.class) || m.isAnnotationPresent(PutMapping.class)
                || m.isAnnotationPresent(DeleteMapping.class);
    }

    @Test
    @DisplayName("no route is left without @RequirePermission")
    void everyRouteHasAPermission() {
        List<String> bare = new ArrayList<>();
        int routes = 0;
        for (Class<?> controller : CONTROLLERS) {
            for (Method m : controller.getDeclaredMethods()) {
                if (!isRoute(m)) {
                    continue;
                }
                routes++;
                String name = controller.getSimpleName() + "." + m.getName();
                if (!m.isAnnotationPresent(RequirePermission.class) && !PUBLIC_BY_DESIGN.contains(name)) {
                    bare.add(name);
                }
            }
        }
        assertThat(routes).isGreaterThan(30);
        assertThat(bare).as("routes without a permission").isEmpty();
    }
}
