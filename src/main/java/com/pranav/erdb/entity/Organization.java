package com.pranav.erdb.entity;

import com.pranav.erdb.entity.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.List;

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
