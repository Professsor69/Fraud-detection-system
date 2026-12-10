package com.example.fraud.config;

import com.example.fraud.dto.TransactionRequestDTO;
import com.example.fraud.model.Role;
import com.example.fraud.model.User;
import com.example.fraud.model.WatchlistEntry;
import com.example.fraud.model.WatchlistType;
import com.example.fraud.repository.TransactionRepository;
import com.example.fraud.repository.UserRepository;
import com.example.fraud.repository.WatchlistRepository;
import com.example.fraud.service.AuditLogService;
import com.example.fraud.service.FraudRuleConfigService;
import com.example.fraud.service.TransactionService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final WatchlistRepository watchlistRepository;
    private final PasswordEncoder passwordEncoder;
    private final FraudRuleConfigService ruleConfigService;
    private final TransactionService transactionService;
    private final AuditLogService auditLogService;

    public DataInitializer(
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            WatchlistRepository watchlistRepository,
            PasswordEncoder passwordEncoder,
            FraudRuleConfigService ruleConfigService,
            TransactionService transactionService,
            AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.watchlistRepository = watchlistRepository;
        this.passwordEncoder = passwordEncoder;
        this.ruleConfigService = ruleConfigService;
        this.transactionService = transactionService;
        this.auditLogService = auditLogService;
    }

    @Override
    public void run(String... args) {
        ruleConfigService.getConfig();

        if (watchlistRepository.count() == 0) {
            watchlistRepository.save(new WatchlistEntry(
                    WatchlistType.IP_ADDRESS,
                    "198.51.100.66",
                    "Known proxy / credential-stuffing exit node",
                    "system"
            ));
            watchlistRepository.save(new WatchlistEntry(
                    WatchlistType.MERCHANT,
                    "ShadowCrypto Mixer",
                    "Sanctioned high-risk anonymizing merchant",
                    "system"
            ));
        }

        User admin = userRepository.findByEmail("admin@example.com").orElseGet(() -> {
            User u = new User(
                    "admin@example.com",
                    "Admin",
                    passwordEncoder.encode("password123"),
                    "USA",
                    Role.ROLE_ADMIN,
                    "Security Administrator"
            );
            u.setPhoneNumber("+1-555-0100");
            u.setAccountNumber("ACC-0001-0100");
            return userRepository.save(u);
        });

        User alice = userRepository.findByEmail("alice@example.com").orElseGet(() -> {
            User u = new User(
                    "alice@example.com",
                    "Alice",
                    passwordEncoder.encode("password123"),
                    "USA",
                    Role.ROLE_USER,
                    "Alice Smith"
            );
            u.setPhoneNumber("+1-555-0101");
            u.setAccountNumber("ACC-4489-1024");
            return userRepository.save(u);
        });

        User bob = userRepository.findByEmail("bob@example.com").orElseGet(() -> {
            User u = new User(
                    "bob@example.com",
                    "Bob",
                    passwordEncoder.encode("password123"),
                    "Canada",
                    Role.ROLE_USER,
                    "Bob Johnson"
            );
            u.setPhoneNumber("+1-555-0102");
            u.setAccountNumber("ACC-7721-5519");
            return userRepository.save(u);
        });

        if (transactionRepository.count() == 0) {
            transactionService.createAndEvaluateTransaction(
                    new TransactionRequestDTO(124.50, "New York, USA", "USD", "Metro Grocery", "4111-1111-1111-4242", alice.getAccountNumber()),
                    alice, "192.168.1.10");
            transactionService.createAndEvaluateTransaction(
                    new TransactionRequestDTO(450.00, "Toronto, Canada", "USD", "Maple Electronics", "4532-2222-3333-8891", bob.getAccountNumber()),
                    bob, "192.168.1.24");
            transactionService.createAndEvaluateTransaction(
                    new TransactionRequestDTO(3150.00, "London, UK", "USD", "Luxury Timepieces", "4111-1111-1111-4242", alice.getAccountNumber()),
                    alice, "185.44.12.9");
            transactionService.createAndEvaluateTransaction(
                    new TransactionRequestDTO(6400.00, "Iran", "USD", "Offshore Wire Exchange", "4532-2222-3333-8891", bob.getAccountNumber()),
                    bob, "45.88.19.120");
            transactionService.createAndEvaluateTransaction(
                    new TransactionRequestDTO(210.00, "France", "USD", "Paris Bistro", "4111-1111-1111-4242", alice.getAccountNumber()),
                    alice, "82.11.44.10");

            auditLogService.record(
                    admin.getEmail(),
                    admin.getRole().name(),
                    "SYSTEM_INITIALIZED",
                    "PLATFORM",
                    "v1.0.0",
                    "Seeded default accounts, fraud rules, watchlist entries, and baseline encrypted transactions",
                    "127.0.0.1"
            );
        }
    }
}
