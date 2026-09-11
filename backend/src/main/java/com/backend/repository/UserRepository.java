package com.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.backend.entity.User;

import jakarta.transaction.Transactional;

public interface UserRepository extends JpaRepository<User, Long> {
        
        @EntityGraph(attributePaths = "roles")
        @Query("select u from User u where lower(trim(u.email)) = lower(trim(:email))")
        Optional<User> findByEmail(String email);

        @EntityGraph(attributePaths = "roles")
        @Query("select u from User u where lower(trim(u.email)) = lower(trim(:email))")
        Optional<User> findByEmailIgnoreCase(String email);
        
        Optional<User> findByProviderAndProviderSubject(String provider, String providerSubject);

        @Transactional
        @Modifying
        @Query("update User u set u.password = ?2 where u.email = ?1")
        void updatePassword(String email, String password);
    
}
