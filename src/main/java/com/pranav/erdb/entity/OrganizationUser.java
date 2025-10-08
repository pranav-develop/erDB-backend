package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import com.pranav.erdb.entity.enums.UserRole;
import jakarta.persistence.*;
import org.hibernate.annotations.ColumnDefault;

@Entity
public class OrganizationUser extends BaseEntity {

    @Column(nullable = false)
    @ColumnDefault("'USER'")
    @Enumerated(EnumType.STRING)
    private UserRole role = UserRole.USER;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;
}
