package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import jakarta.persistence.*;

import java.util.List;

@Entity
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

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "user_password", referencedColumnName = "id")
    private UserPassword userPassword;

}
