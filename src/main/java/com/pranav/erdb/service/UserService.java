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

import com.pranav.erdb.entity.User;
import com.pranav.erdb.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    public User createUser(User user) {
        return userRepository.save(user);
    }

    public User getUserByEmail(String email) {
        return userRepository.getUserByEmail(email);
    }

    public User getUserById(String userId) {
        Optional<User> userOptional =  userRepository.findById(userId);
        return userOptional.orElse(null);
    }
    public User getActiveUserById(String id) {
        Optional<User> user = userRepository.findById(id);
        if (user.isPresent() && User.Status.ACTIVE.equals(user.get().getStatus())) {
            return user.get();
        }
        return null;
    }
}
