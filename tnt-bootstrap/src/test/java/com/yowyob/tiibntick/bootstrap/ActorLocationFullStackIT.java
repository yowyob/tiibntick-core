package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.actor.application.command.UpdateActorLocationCommand;
import com.yowyob.tiibntick.core.actor.application.port.in.IUpdateActorLocationUseCase;
import com.yowyob.tiibntick.core.actor.application.port.out.IFreelancerRepository;
import com.yowyob.tiibntick.core.actor.domain.model.ActorType;
import com.yowyob.tiibntick.core.actor.domain.model.LocationSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** IDF-011 on the real database: a position write touches the position only, and a profile is read inside its tenant. */
@DisplayName("Profils — position ciblée et filtre de tenant")
class ActorLocationFullStackIT extends RolesFullStackITBase {

    @Autowired IUpdateActorLocationUseCase locations;
    @Autowired IFreelancerRepository freelancers;

    @Test
    @DisplayName("a ping writes the position only (the rating written meanwhile survives); another tenant sees nothing")
    void pingDoesNotOverwriteTheRest() {
        UUID id = UUID.randomUUID(), actor = UUID.randomUUID();
        db.sql("INSERT INTO tnt_actor.freelancer_profiles (id, tenant_id, actor_id, created_at, updated_at) "
                        + "VALUES (:i, :t, :a, now(), now())")
                .bind("i", id).bind("t", TENANT).bind("a", actor).fetch().rowsUpdated().block(WAIT);

        // the rating is written by another path between the profile read and the ping: the ping must not undo it
        db.sql("UPDATE tnt_actor.freelancer_profiles SET rating_score = 4.5, rating_total = 7 WHERE id = :i")
                .bind("i", id).fetch().rowsUpdated().block(WAIT);
        locations.updateLocation(new UpdateActorLocationCommand(
                TENANT, actor, ActorType.FREELANCER, 4.05, 9.7, 12.0, LocationSource.GPS)).block(WAIT);

        Map<String, Object> row = db.sql("SELECT location_lat, location_lng, location_source, rating_score, rating_total "
                        + "FROM tnt_actor.freelancer_profiles WHERE id = :i").bind("i", id).fetch().one().block(WAIT);
        assertThat(((Number) row.get("location_lat")).doubleValue()).isEqualTo(4.05);
        assertThat(((Number) row.get("location_lng")).doubleValue()).isEqualTo(9.7);
        assertThat(row.get("location_source")).isEqualTo("GPS");
        assertThat(((Number) row.get("rating_score")).doubleValue()).isEqualTo(4.5);
        assertThat(((Number) row.get("rating_total")).intValue()).isEqualTo(7);

        // a ping for an actor of another tenant matches nothing
        locations.updateLocation(new UpdateActorLocationCommand(
                UUID.randomUUID(), actor, ActorType.FREELANCER, 1.0, 1.0, null, LocationSource.GPS)).block(WAIT);
        assertThat(((Number) db.sql("SELECT location_lat FROM tnt_actor.freelancer_profiles WHERE id = :i")
                .bind("i", id).fetch().one().block(WAIT).get("location_lat")).doubleValue()).isEqualTo(4.05);

        // findById is filtered by tenant
        assertThat(freelancers.findById(TENANT, id).block(WAIT)).isNotNull();
        assertThat(freelancers.findById(UUID.randomUUID(), id).block(WAIT)).isNull();
    }
}
