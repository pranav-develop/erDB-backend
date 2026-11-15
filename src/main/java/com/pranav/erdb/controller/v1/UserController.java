package com.pranav.erdb.controller.v1;

import com.pranav.erdb.configs.ResolveUserContext;
import com.pranav.erdb.controller.ControllerRoutes;
import com.pranav.erdb.dto.auth.UserDTO;
import com.pranav.erdb.dto.response.APIResponse;
import com.pranav.erdb.entity.User;
import com.pranav.erdb.mapper.UserMapper;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ControllerRoutes.PRIVATE_ROUTE_V1 + "/user")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    private final UserMapper userMapper;

    @GetMapping
    public ResponseEntity<APIResponse<UserDTO>> getUserDetails(@ResolveUserContext UserContext userContext) {
        User user = userService.getUserById(userContext.getUserId());
        return new ResponseEntity<>(APIResponse.build(userMapper.toDTO(user), null, "User fetched successfully"), HttpStatus.OK);
    }
}
