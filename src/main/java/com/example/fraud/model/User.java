package com.example.fraud.model;

import com.example.fraud.security.EncryptedStringConverter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "app_user", indexes = {
        @Index(name = "idx_user_email", columnList = "email", unique = true),
        @Index(name = "idx_user_username", columnList = "username", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"password", "transactions"})
@EqualsAndHashCode(of = "id")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 160)
    private String email;

    @Column(unique = true, nullable = false, length = 80)
    private String username;

    @JsonIgnore
    @Column(nullable = false)
    private String password;

    private String fullName;

    @Column(nullable = false, length = 100)
    private String country;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 512)
    private String phoneNumber;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 512)
    private String accountNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Role role;

    @Column(nullable = false)
    private boolean accountLocked = false;

    @Column(length = 255)
    private String lockReason;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @JsonIgnore
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private Set<Transaction> transactions = new HashSet<>();

    public User(String email, String username, String password, String country, Role role, String fullName) {
        this.email = email;
        this.username = username;
        this.password = password;
        this.country = country;
        this.role = role;
        this.fullName = fullName;
        this.createdAt = LocalDateTime.now();
    }
}
