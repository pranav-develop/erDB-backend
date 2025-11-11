package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

@Entity
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class UserPassword extends BaseEntity {

    @Column(nullable = false)
    private String passwordHash;

    @OneToOne
    @JoinColumn(name="user_id")
    private User user;

}
