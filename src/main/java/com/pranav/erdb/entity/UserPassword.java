package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import jakarta.persistence.*;
import org.hibernate.annotations.ColumnDefault;

@Entity
public class UserPassword extends BaseEntity {

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String salt;

    @OneToOne(mappedBy = "user")
    private User user;

}
