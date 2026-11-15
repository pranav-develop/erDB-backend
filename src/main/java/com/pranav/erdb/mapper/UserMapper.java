package com.pranav.erdb.mapper;

import com.pranav.erdb.dto.auth.UserDTO;
import com.pranav.erdb.entity.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {
    UserDTO toDTO(User entity);

    User toEntity(UserDTO dto);
}
