/*
 * Author: Pranav Shukla
 * Created On: 2025/11/11 22:57
 *
 * Copyright © 2025 Pranav Shukla. All rights reserved.
 * This source code is proprietary and confidential.
 * Unauthorized copying or distribution of this file, via any medium,
 * is strictly prohibited without the express permission of Pranav Shukla.
 */

package com.pranav.erdb.controller.v1;

import com.pranav.erdb.controller.ControllerRoutes;
import com.pranav.erdb.dto.auth.EmailPasswordLoginDTO;
import com.pranav.erdb.dto.auth.EmailPasswordSignUpDTO;
import com.pranav.erdb.dto.response.APIResponse;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(ControllerRoutes.PUBLIC_ROUTE + "/auth")
public class AuthController {

    @Autowired
    AuthService authService;

    @PostMapping("/signup")
    public ResponseEntity<APIResponse<Void>> signupUserPassword(@RequestBody EmailPasswordSignUpDTO emailPasswordSignUpDTO) throws ValidationException {
        authService.signUpEmailPassword(emailPasswordSignUpDTO);
        return new ResponseEntity<>(APIResponse.build(null, false, "Signup Successful"),HttpStatus.CREATED);
    }

    public ResponseEntity<APIResponse<Void>> loginUserPassword(@RequestBody EmailPasswordLoginDTO emailPasswordSignUpDTO) throws ValidationException {
        authService.loginEmailPassword(emailPasswordSignUpDTO);
    }

}
