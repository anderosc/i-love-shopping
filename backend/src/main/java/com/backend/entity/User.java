package com.backend.entity;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Convert;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import com.backend.entity.converter.EncryptedStringConverter;
import com.backend.security.SensitiveLookupHash;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "email", nullable = false, columnDefinition = "text")
    private String email;

    @Column(name = "email_hash", nullable = false, unique = true, length = 44)
    private String emailHash;

     @Column(name = "password")
    private String password;

    @Column(name = "provider")
    private String provider;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "provider_subject", columnDefinition = "text")
    private String providerSubject;

    @Column(name = "provider_subject_hash", length = 44)
    private String providerSubjectHash;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "first_name", columnDefinition = "text")
    private String firstName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "last_name", columnDefinition = "text")
    private String lastName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "phone_number", columnDefinition = "text")
    private String phoneNumber;

    @Column(name = "enabled")
    private boolean enabled;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @OneToOne(mappedBy = "user", cascade = jakarta.persistence.CascadeType.ALL, orphanRemoval = true)
    private User2FA user2FA;


    @ManyToMany
    @JoinTable(
        name="user_roles",
        joinColumns = @JoinColumn(name="user_id"),
        inverseJoinColumns = @JoinColumn(name="role_id")
    )
    private Set<UserRole> roles = new HashSet<>();
    
    
    // Constructor(s)
    //empty for general use
    public User() {
    }

    // Google login
    public User(String firstName, String lastName, String email, String providerSubject) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.providerSubject = providerSubject;
    }

    @PrePersist
    @PreUpdate
    protected void updateLookupHashes() {
        emailHash = SensitiveLookupHash.hash(normalizeEmail(email));
        providerSubjectHash = SensitiveLookupHash.hash(providerSubject);
    }

    private String normalizeEmail(String value) {
        if (value == null) {
            return null;
        }
        return value.trim().toLowerCase(java.util.Locale.ROOT);
    }
    

}
