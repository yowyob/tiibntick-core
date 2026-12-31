package com.yowyob.tiibntick.core.agency.fleet.domain;

import com.yowyob.tiibntick.core.agency.fleet.domain.vo.VehicleStatus;
import com.yowyob.tiibntick.core.agency.fleet.domain.vo.VehicleType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VehicleTest {

    private static Vehicle available() {
        return Vehicle.add(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, "LT-123-AB", "Yamaha", "YBR", 2022,
                VehicleType.MOTORCYCLE, Instant.now());
    }

    @Test
    void aNewVehicleIsAvailable() {
        assertThat(available().getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
    }

    @Test
    void onlyAnAvailableVehicleCanBeAssigned() {
        Vehicle v = available();
        UUID deliverer = UUID.randomUUID();
        v.assign(deliverer, Instant.now());
        assertThat(v.getStatus()).isEqualTo(VehicleStatus.ASSIGNED);
        assertThat(v.getAssignedDelivererId()).isEqualTo(deliverer);
        assertThatThrownBy(() -> v.assign(UUID.randomUUID(), Instant.now())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void unassigningFreesAnAssignedVehicle() {
        Vehicle v = available();
        v.assign(UUID.randomUUID(), Instant.now());
        v.unassign(Instant.now());
        assertThat(v.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThat(v.getAssignedDelivererId()).isNull();
    }

    @Test
    void unassigningNeverBringsARetiredVehicleBackToService() {
        Vehicle v = available();
        v.retire(Instant.now());
        v.unassign(Instant.now());
        assertThat(v.getStatus()).isEqualTo(VehicleStatus.RETIRED);
    }

    @Test
    void unassigningAVehicleInMaintenanceKeepsItInMaintenance() {
        Vehicle v = available();
        v.sendToMaintenance(Instant.now());
        v.unassign(Instant.now());
        assertThat(v.getStatus()).isEqualTo(VehicleStatus.IN_MAINTENANCE);
    }

    @Test
    void maintenanceDropsTheAssignmentAndIsLeftOnlyFromMaintenance() {
        Vehicle v = available();
        v.assign(UUID.randomUUID(), Instant.now());
        v.sendToMaintenance(Instant.now());
        assertThat(v.getAssignedDelivererId()).isNull();
        v.returnFromMaintenance(Instant.now());
        assertThat(v.getStatus()).isEqualTo(VehicleStatus.AVAILABLE);
        assertThatThrownBy(() -> v.returnFromMaintenance(Instant.now())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aRetiredVehicleCannotGoToMaintenance() {
        Vehicle v = available();
        v.retire(Instant.now());
        assertThatThrownBy(() -> v.sendToMaintenance(Instant.now())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void linkingNeedsAnIdentifier() {
        Vehicle v = available();
        assertThatThrownBy(() -> v.linkCoreVehicle(null, Instant.now())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> v.linkFleetMan(" ", null, Instant.now())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void d403_aVehicleHoldsUpToSixPicturesWithoutBlanksOrDuplicates() {
        Vehicle v = available();
        assertThat(v.getPhotoUrls()).isEmpty();
        v.replacePhotos(java.util.Arrays.asList("https://x/a.jpg", " ", null, "https://x/a.jpg", "uploads/images/b.png"), Instant.now());
        assertThat(v.getPhotoUrls()).containsExactly("https://x/a.jpg", "uploads/images/b.png");
        v.replacePhotos(java.util.List.of("1", "2", "3", "4", "5", "6"), Instant.now());
        assertThat(v.getPhotoUrls()).hasSize(6);
        assertThatThrownBy(() -> v.replacePhotos(java.util.List.of("1", "2", "3", "4", "5", "6", "7"), Instant.now()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(v.getPhotoUrls()).hasSize(6);
        v.replacePhotos(null, Instant.now());
        assertThat(v.getPhotoUrls()).isEmpty();
    }

    @Test
    void d403_aPictureAddressIsAWebUrlOrAPathNeverAScriptOrADataUrl() {
        Vehicle v = available();
        for (String bad : new String[]{"javascript:alert(1)", "data:image/png;base64,AAAA", "//evil.example/x.jpg",
                "ftp://x/a.jpg", "https://x/a\n.jpg"}) {
            assertThatThrownBy(() -> v.replacePhotos(java.util.List.of(bad), Instant.now()))
                    .as(bad).isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> v.replacePhotos(java.util.List.of("https://x/" + "a".repeat(1100)), Instant.now()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
