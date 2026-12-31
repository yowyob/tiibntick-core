package com.yowyob.tiibntick.core.gofreelancer.domain.model;

import java.util.UUID;
import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.yowyob.tiibntick.common.persistence.TntPersistableEntity;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Table("contacts")
public class Contact implements Persistable<UUID>, TntPersistableEntity {
    /** The id is assigned by the application: without this flag Spring Data issues an UPDATE that touches no row. */
    @Transient @JsonIgnore private boolean isNew = true;

    @Override
    @JsonIgnore
    public boolean isNew() { return isNew; }

    @Override
    public void markNotNew() { this.isNew = false; }

    @Id
    @Column("id")
    private UUID id;

    @Column("user_id")
    private UUID userId;

    @Column("first_name")
    private String firstName;

    @Column("last_name")
    private String lastName;

    @Column("email")
    private String email;

    @Column("phone")
    private String phone;
}
