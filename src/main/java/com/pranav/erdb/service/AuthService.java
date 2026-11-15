/*
 * Author: Pranav Shukla
 * Created On: 2025/10/14 19:38
 *
 * Copyright © 2025 Pranav Shukla. All rights reserved.
 * This source code is proprietary and confidential.
 * Unauthorized copying or distribution of this file, via any medium,
 * is strictly prohibited without the express permission of Pranav Shukla.
 */

package com.pranav.erdb.service;

import com.pranav.erdb.cache.TokenCache;
import com.pranav.erdb.dto.auth.EmailPasswordLoginDTO;
import com.pranav.erdb.dto.auth.EmailPasswordSignUpDTO;
import com.pranav.erdb.dto.auth.JwtTokenPair;
import com.pranav.erdb.dto.auth.ValidationResponse;
import com.pranav.erdb.entity.User;
import com.pranav.erdb.entity.UserPassword;
import com.pranav.erdb.errors.UnauthorizedException;
import com.pranav.erdb.errors.ValidationException;
import com.pranav.erdb.repositories.UserRepository;
import com.pranav.erdb.utils.GeneralUtils;
import com.pranav.erdb.validator.DataValidatorFactory;
import com.pranav.erdb.validator.Validator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class AuthService {

    private static final String INVALID_CREDENTIALS_MESSAGE = "Invalid email or password";

    @Autowired
    private DataValidatorFactory dataValidatorFactory;
    @Autowired
    private BCryptPasswordEncoder bCryptPasswordEncoder;
    @Autowired
    private UserService userService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private TokenService tokenService;
    @Autowired
    private TokenCache tokenCache;


    private boolean validateUserPassword(String passwordHash, String rawPassword) {
        return bCryptPasswordEncoder.matches(rawPassword, passwordHash);
    }

    private UserPassword generateUserPassword(String password) {
        final String passwordHash = bCryptPasswordEncoder.encode(password);
        return UserPassword.builder()
                .passwordHash(passwordHash).build();
    }

    public void signUpEmailPassword(EmailPasswordSignUpDTO emailPasswordSignUpDTO) throws ValidationException {
        emailPasswordSignUpDTO.setEmail(GeneralUtils.normalizeEmail(emailPasswordSignUpDTO.getEmail()));

        Validator<EmailPasswordSignUpDTO> validator = dataValidatorFactory.getDataValidator(EmailPasswordSignUpDTO.class);

        ValidationResponse validationResponse = validator.validate(emailPasswordSignUpDTO);

        if(!GeneralUtils.isEmpty(validationResponse.getMessages())) {
            throw new ValidationException("Validation Error while signup", validationResponse);
        }

        if (userRepository.existsByEmail(emailPasswordSignUpDTO.getEmail())) {
            throw new ValidationException("Email already registered", ValidationResponse.builder()
                    .messages(List.of(ValidationResponse.ValidationMessage.builder()
                            .key("email")
                            .message("Email already registered")
                            .build()))
                    .build());
        }

        User user = User.builder()
                .email(emailPasswordSignUpDTO.getEmail())
                .name(emailPasswordSignUpDTO.getName().trim())
                .build();

        UserPassword password = this.generateUserPassword(emailPasswordSignUpDTO.getPassword());
        password.setUser(user);
        user.setUserPassword(password);

        userService.createUser(user);
    }

    public JwtTokenPair loginEmailPassword(EmailPasswordLoginDTO emailPasswordLoginDTO) throws ValidationException {
        emailPasswordLoginDTO.setEmail(GeneralUtils.normalizeEmail(emailPasswordLoginDTO.getEmail()));
        Validator<EmailPasswordLoginDTO> validator = dataValidatorFactory.getDataValidator(EmailPasswordLoginDTO.class);
        ValidationResponse validationResponse = validator.validate(emailPasswordLoginDTO);
        if(!GeneralUtils.isEmpty(validationResponse.getMessages())) {
            throw new ValidationException("Validation Error while login", validationResponse);
        }
        User user = userRepository.getUserByEmail(emailPasswordLoginDTO.getEmail());
        if(user == null || !User.Status.ACTIVE.equals(user.getStatus())) {
            log.warn("No active user found with email: {}", emailPasswordLoginDTO.getEmail());
            throw new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE);
        }

        boolean isPasswordValid = this.validateUserPassword(user.getUserPassword().getPasswordHash(), emailPasswordLoginDTO.getPassword());
        if (!isPasswordValid) {
            log.warn("Invalid password for user: {}", emailPasswordLoginDTO.getEmail());
            throw new UnauthorizedException(INVALID_CREDENTIALS_MESSAGE);
        }

        // Generate jwt
        return tokenService.generateJwtPair(user);
    }

    public JwtTokenPair validateTokenAndGetNewPair(String refreshToken) {
        if (tokenCache.isRefreshTokenInvalidated(refreshToken)) {
            throw new UnauthorizedException("Refresh token has been invalidated");
        }
        String userId = tokenService.validateRefreshToken(refreshToken);
        if(GeneralUtils.isEmpty(userId)) {
            throw new UnauthorizedException("Invalid refresh token");
        }
        User user = userService.getActiveUserById(userId);
        if(GeneralUtils.isEmpty(user)) {
            throw new UnauthorizedException("User is not active");
        }
        tokenCache.invalidateRefreshToken(refreshToken);
        return tokenService.generateJwtPair(user);
    }

    public void invalidateRefreshToken(String refreshToken) {
        tokenCache.invalidateRefreshToken(refreshToken);
    }
}
