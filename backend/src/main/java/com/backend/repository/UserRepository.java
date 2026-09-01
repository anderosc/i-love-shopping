package com.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.backend.entity.Users;

public interface UserRepository extends JpaRepository<Users, Long> {
        
        @EntityGraph(attributePaths = "roles")
        Optional<Users> findByEmail(String email);
        
    
}
