package com.pranav.erdb.dto.organization;

import com.pranav.erdb.entity.enums.UserRole;
import lombok.*;
import lombok.experimental.SuperBuilder;

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
public class OrganizationWithRoleDTO extends OrganizationDTO {
    private UserRole role;
}
