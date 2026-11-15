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

import com.pranav.erdb.configs.TokenConfig;
import com.pranav.erdb.controller.ControllerRoutes;
import com.pranav.erdb.dto.auth.EmailPasswordLoginDTO;
import com.pranav.erdb.dto.auth.EmailPasswordSignUpDTO;
import com.pranav.erdb.dto.auth.JwtTokenPair;
import com.pranav.erdb.dto.response.APIResponse;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.service.AuthService;
import com.pranav.erdb.utils.Constants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping(ControllerRoutes.PUBLIC_ROUTE_V1 + "/auth")
public class AuthController {

    @Autowired
    AuthService authService;

    @Autowired
    TokenConfig tokenConfig;

    @Value("${app.cookie.secure:true}")
    private boolean secureCookie;

    @PostMapping("/signup")
    public ResponseEntity<APIResponse<Void>> signupUserPassword(@RequestBody EmailPasswordSignUpDTO emailPasswordSignUpDTO) throws ValidationException {
        authService.signUpEmailPassword(emailPasswordSignUpDTO);
        return new ResponseEntity<>(APIResponse.build(null, false, "Signup Successful"),HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<APIResponse<Void>> loginUserPassword(@RequestBody EmailPasswordLoginDTO emailPasswordSignUpDTO) throws ValidationException {
        JwtTokenPair tokenPair = authService.loginEmailPassword(emailPasswordSignUpDTO);
        //Setting cookie in response header
        ResponseCookie cookie = buildRefreshCookie(tokenPair.getRefreshToken(), refreshCookieMaxAge());
        return ResponseEntity.status(HttpStatus.OK).header(HttpHeaders.SET_COOKIE, cookie.toString()).header(Constants.ACCESS_TOKEN_HEADER, tokenPair.getAccessToken()).header("Access-Control-Expose-Headers", Constants.ACCESS_TOKEN_HEADER).body(APIResponse.build(null, false, "Login Successful"));
    }

    @PostMapping("/logout")
    public ResponseEntity<APIResponse<Void>> logout(@CookieValue(name = Constants.REFRESH_TOKEN_HEADER, required = false) String refreshToken) {
        if (refreshToken != null) {
            authService.invalidateRefreshToken(refreshToken);
        }
        ResponseCookie refreshCookie = buildRefreshCookie("", Duration.ZERO);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(APIResponse.build(null, false, "Logout Successful"));
    }

    @PostMapping("/refresh")
    public ResponseEntity<APIResponse<Void>> refreshToken(@CookieValue(name = Constants.REFRESH_TOKEN_HEADER, required = false) String refreshToken) {
        if (refreshToken == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(APIResponse.build(null, true, "Refresh token not present"));
        }
        JwtTokenPair tokenPair = authService.validateTokenAndGetNewPair(refreshToken);
        //Setting cookie in response header
        ResponseCookie cookie = buildRefreshCookie(tokenPair.getRefreshToken(), refreshCookieMaxAge());
        return ResponseEntity.status(HttpStatus.OK).header(HttpHeaders.SET_COOKIE, cookie.toString()).header(Constants.ACCESS_TOKEN_HEADER, tokenPair.getAccessToken()).header("Access-Control-Expose-Headers", Constants.ACCESS_TOKEN_HEADER).body(APIResponse.build(null, false, "Login Successful"));
    }

    private Duration refreshCookieMaxAge() {
        return Duration.ofMillis(tokenConfig.getRefreshTokenExpirationMs());
    }

    private ResponseCookie buildRefreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(Constants.REFRESH_TOKEN_HEADER, value)
                .maxAge(maxAge)
                .secure(secureCookie)
                .httpOnly(true)
                .path("/")
                .sameSite("Strict")
                .build();
    }

}
