package com.example.fraud.model;

import com.example.fraud.security.EncryptedStringConverter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transactions", indexes = {
        @Index(name = "idx_txn_user_time", columnList = "user_id, timestamp"),
        @Index(name = "idx_txn_status", columnList = "status"),
        @Index(name = "idx_txn_timestamp", columnList = "timestamp")
})
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = "user")
@EqualsAndHashCode(of = "id")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String transactionRef;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 10)
    private String currency = "USD";

    @Column(nullable = false, length = 100)
    private String location;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 512)
    private String merchantName;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 512)
    private String cardNumber;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 512)
    private String accountNumber;

    @Convert(converter = EncryptedStringConverter.class)
    @Column(length = 512)
    private String ipAddress;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionStatus status;

    @Column(nullable = false)
    private int riskScore;

    @Column(length = 512)
    private String triggeredRules;

    @Column(nullable = false)
    private double evaluationTimeMs;

    private String reviewedBy;
    private LocalDateTime reviewedAt;
    private String reviewNotes;

    @Column(nullable = false)
    private boolean disputed = false;

    @Column(length = 500)
    private String disputeReason;

    private LocalDateTime disputedAt;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 80)
    private String username;
}
