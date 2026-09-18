package com.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.backend.entity.User;
import com.backend.security.SensitiveLookupHash;

public interface UserRepository extends JpaRepository<User, Long> {

        default Optional<User> findByEmail(String email) {
                String normalizedEmail = normalizeEmail(email);
                return findByEmailLookup(normalizedEmail, SensitiveLookupHash.hash(normalizedEmail));
        }

        @EntityGraph(attributePaths = "roles")
        @Query("select u from User u where u.emailHash = :emailHash or lower(trim(u.email)) = lower(trim(:email))")
        Optional<User> findByEmailLookup(@Param("email") String email, @Param("emailHash") String emailHash);

        default Optional<User> findByEmailHash(String emailHash) {
                return findByEmailLookup(null, emailHash);
        }

        default Optional<User> findByEmailIgnoreCase(String email) {
                return findByEmail(email);
        }

        @EntityGraph(attributePaths = "roles")
        @Query("select u from User u where u.provider = :provider and (u.providerSubjectHash = :providerSubjectHash or u.providerSubject = :providerSubject)")
        Optional<User> findByProviderAndProviderSubjectLookup(
                @Param("provider") String provider,
                @Param("providerSubject") String providerSubject,
                @Param("providerSubjectHash") String providerSubjectHash);

        default Optional<User> findByProviderAndProviderSubjectHash(String provider, String providerSubjectHash) {
                return findByProviderAndProviderSubjectLookup(provider, null, providerSubjectHash);
        }

        default Optional<User> findByProviderAndProviderSubject(String provider, String providerSubject) {
                return findByProviderAndProviderSubjectLookup(provider, providerSubject, SensitiveLookupHash.hash(providerSubject));
        }

        private static String normalizeEmail(String email) {
                if (email == null) {
                        return null;
                }
                return email.trim().toLowerCase(java.util.Locale.ROOT);
        }

}
