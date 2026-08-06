package com.backend.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.auth.UserEntity.User;


    public interface UserRepository extends JpaRepository<User, Long> {
    User findByEmail(String email);
}

