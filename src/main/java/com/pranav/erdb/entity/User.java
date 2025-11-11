package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;

import java.util.List;

@Entity
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "users")
public class User extends BaseEntity {
    @Column
    private String name;

    @Column(unique = true,  nullable = false)
    private String email;

    @Column(unique = true)
    private String phone;

    @Column
    private String profileImage;

    @OneToMany(mappedBy = "user")
    private List<OrganizationUser> organizationUsers;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL)
    private UserPassword userPassword;

}
