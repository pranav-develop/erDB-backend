package com.pranav.erdb.repositories;

import com.pranav.erdb.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, String> {
    User getUserByEmail(String email);

    boolean existsByEmail(String email);
}
