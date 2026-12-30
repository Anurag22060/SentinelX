package com.sentinelx.config;

import com.sentinelx.dto.AccountDtos.CreateAccountRequest;
import com.sentinelx.dto.FraudDtos.DeviceRequest;
import com.sentinelx.dto.InvestigationDtos.CreateInvestigationRequest;
import com.sentinelx.dto.TransactionDtos.CreateTransactionRequest;
import com.sentinelx.entity.*;
import com.sentinelx.repository.*;
import com.sentinelx.service.*;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates demo users (and optionally 30 days of synthetic activity) on an empty database. */
@Component
public class DataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository users;
    private final AccountRepository accounts;
    private final FraudAlertRepository alerts;
    private final PasswordEncoder encoder;
    private final AccountService accountService;
    private final TransactionService transactionService;
    private final FraudConfigService fraudConfig;
    private final InvestigationService investigationService;
    private final String password;
    private final boolean demoData;
    private final String googleAdminEmail;

    public DataSeeder(UserRepository users, AccountRepository accounts, FraudAlertRepository alerts,
            PasswordEncoder encoder, AccountService accountService, TransactionService transactionService,
            FraudConfigService fraudConfig, InvestigationService investigationService,
            @Value("${sentinelx.seed.password}") String password,
            @Value("${sentinelx.seed.demo-data}") boolean demoData,
            @Value("${sentinelx.google.admin-email}") String googleAdminEmail) {
        this.googleAdminEmail = googleAdminEmail.trim().toLowerCase(java.util.Locale.ROOT);
        this.users = users;
        this.accounts = accounts;
        this.alerts = alerts;
        this.encoder = encoder;
        this.accountService = accountService;
        this.transactionService = transactionService;
        this.fraudConfig = fraudConfig;
        this.investigationService = investigationService;
        this.password = password;
        this.demoData = demoData;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.count() == 0) {
            if (password.isBlank()) {
                log.warn("No users exist and SENTINELX_SEED_PASSWORD is empty: nobody can sign in");
                return;
            }
            seedUser("admin", "Asha Menon", Role.ADMIN);
            seedUser("analyst", "Daniel Okafor", Role.FRAUD_ANALYST);
            seedUser("investigator", "Priya Raman", Role.INVESTIGATOR);
            seedUser("auditor", "Lukas Weber", Role.AUDITOR);
            log.info("Seeded demo users");
        }
        linkGoogleAdmin();
        if (demoData && accounts.count() == 0) seedActivity();
    }

    /** Lets the first administrator use Google sign-in without already being signed in. */
    private void linkGoogleAdmin() {
        if (googleAdminEmail.isBlank() || users.existsByEmail(googleAdminEmail)) return;
        users.findByUsername("admin").filter(u -> u.getEmail() == null).ifPresent(u -> {
            u.setEmail(googleAdminEmail);
            users.save(u);
            log.info("Linked the admin user to the configured Google address");
        });
    }

    private void seedUser(String username, String name, Role role) {
        User u = new User();
        u.setUsername(username);
        u.setFullName(name);
        u.setRole(role);
        u.setPasswordHash(encoder.encode(password));
        u.setCreatedAt(Instant.now());
        users.save(u);
    }

    private void seedActivity() {
        Random random = new Random(42);
        String[][] holders = {{"Northwind Traders", "US"}, {"Meera Iyer", "IN"}, {"Oliver Grant", "GB"},
                {"Helios Logistics", "DE"}, {"Sofia Marquez", "ES"}, {"Tan Wei Ming", "SG"},
                {"Fatima Al Suwaidi", "AE"}, {"Blue Harbor Cafe", "US"}, {"Arjun Kapoor", "IN"},
                {"Emma Lindqvist", "SE"}, {"Kenji Watanabe", "JP"}, {"Lagos Fresh Foods", "NG"}};
        String[] merchants = {"Amazon", "Uber", "Shell", "Apple Store", "Booking.com", "Carrefour", "Netflix",
                "Steam", "IKEA", "City Power", "Wise Transfer", "CoinVault Exchange"};
        String[] foreign = {"RU", "BR", "KP", "VN", "RO"};
        List<String> numbers = new ArrayList<>();
        for (String[] holder : holders) {
            numbers.add(accountService.create(new CreateAccountRequest(holder[0], "USD",
                    BigDecimal.valueOf(150_000 + random.nextInt(250_000)), null, null, holder[1])).accountNumber());
        }
        fraudConfig.addDevice(new DeviceRequest("dev-emulator-9f3a", "Emulator fingerprint seen in card testing"));

        Instant now = Instant.now();
        int total = 320;
        for (int i = 0; i < total; i++) {
            // Spread evenly over 30 days, ending an hour ago so live tests are not affected.
            Instant at = now.minus(Duration.ofHours(1))
                    .minus(Duration.ofMinutes((long) (total - 1 - i) * 30 * 24 * 60 / total));
            int who = random.nextInt(numbers.size());
            double roll = random.nextDouble();
            BigDecimal amount = BigDecimal.valueOf(500 + random.nextInt(90_000), 2);
            String country = holders[who][1];
            String device = "dev-" + holders[who][1].toLowerCase() + "-" + who;
            if (roll > 0.955) amount = BigDecimal.valueOf(10_500 + random.nextInt(30_000));
            if (random.nextDouble() > 0.955) country = foreign[random.nextInt(foreign.length)];
            if (random.nextDouble() > 0.97) device = "dev-emulator-9f3a";
            transactionService.createAt(new CreateTransactionRequest(numbers.get(who), amount, "USD",
                    random.nextInt(8) == 0 ? TransactionType.DEPOSIT : TransactionType.PAYMENT,
                    merchants[random.nextInt(merchants.length)], country, null, device, "Seeded device"), null, at);
        }
        alerts.findAll().stream().limit(4).forEach(a -> investigationService.create(
                new CreateInvestigationRequest(a.getReference(), null, "investigator")));
        log.info("Seeded {} accounts and {} transactions", numbers.size(), total);
    }
}
