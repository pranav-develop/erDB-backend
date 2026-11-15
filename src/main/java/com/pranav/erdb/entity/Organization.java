package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table
public class Organization extends BaseEntity {
    @Column
    private String name;

    @Column
    private String logo;

    @OneToMany(mappedBy = "organization")
    private List<OrganizationUser> userList;
}
