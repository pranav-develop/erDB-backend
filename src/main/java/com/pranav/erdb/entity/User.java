package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "users")
public class User extends BaseEntity {

    public enum Status {
        ACTIVE,
        INACTIVE
    }

    @Column
    private String name;

    @Column(unique = true,  nullable = false)
    private String email;

    @Column(unique = true)
    private String phone;

    @Column
    private String profileImage;

    @Builder.Default
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Status status = Status.ACTIVE;

    @OneToMany(mappedBy = "user")
    private List<OrganizationUser> organizationUsers;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL)
    private UserPassword userPassword;

}
