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
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AuthService {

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

        Validator<EmailPasswordSignUpDTO> validator = dataValidatorFactory.getDataValidator(EmailPasswordSignUpDTO.class);

        ValidationResponse validationResponse = validator.validate(emailPasswordSignUpDTO);

        if(GeneralUtils.isEmpty(validationResponse.getMessages())) {
            throw new ValidationException("Validation Error while signup", validationResponse);
        }

        User user = User.builder()
                .email(emailPasswordSignUpDTO.getEmail().toLowerCase())
                .name("User")
                .build();

        UserPassword password = this.generateUserPassword(emailPasswordSignUpDTO.getPassword());
        password.setUser(user);
        user.setUserPassword(password);

        userService.createUser(user);
    }

    public JwtTokenPair loginEmailPassword(EmailPasswordLoginDTO emailPasswordLoginDTO) throws ValidationException {
        Validator<EmailPasswordLoginDTO> validator = dataValidatorFactory.getDataValidator(EmailPasswordLoginDTO.class);
        ValidationResponse validationResponse = validator.validate(emailPasswordLoginDTO);
        if(GeneralUtils.isEmpty(validationResponse.getMessages())) {
            throw new ValidationException("Validation Error while login", validationResponse);
        }
        User user = userRepository.getUserByEmail(emailPasswordLoginDTO.getEmail());
        if(user == null) {
            log.error("No user found with email: {}", emailPasswordLoginDTO.getEmail());
            throw new EntityNotFoundException("User with email " + emailPasswordLoginDTO.getEmail() + " not found");
        }

        boolean isPasswordValid = this.validateUserPassword(user.getUserPassword().getPasswordHash(), emailPasswordLoginDTO.getPassword());
        if (!isPasswordValid) {
            log.warn("Invalid password for user: {}", emailPasswordLoginDTO.getEmail());
            throw new ValidationException("Invalid password", validationResponse);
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
            throw new EntityNotFoundException("User with id " + userId + " not found");
        }
        tokenCache.invalidateRefreshToken(refreshToken);
        return tokenService.generateJwtPair(user);
    }

    public void invalidateRefreshToken(String refreshToken) {
        tokenCache.invalidateRefreshToken(refreshToken);
    }
}
