package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import jakarta.persistence.*;

@Entity
public class UserPassword extends BaseEntity {

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String salt;

    @OneToOne
    @JoinColumn(name="user_id")
    private User user;

}
