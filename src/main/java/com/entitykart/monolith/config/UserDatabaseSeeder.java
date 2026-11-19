package com.entitykart.monolith.config;

import com.entitykart.monolith.entity.AddressEntity;
import com.entitykart.monolith.entity.UserEntity;
import com.entitykart.monolith.repository.AddressRepository;
import com.entitykart.monolith.repository.UserRepository;
import com.entitykart.monolith.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
@Profile("!prod")
@ConditionalOnProperty(name = "user.seed.enabled", havingValue = "true", matchIfMissing = true)
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class UserDatabaseSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final UserService userService;

    @Value("${admin.email:entitykart@gmail.com}")
    private String adminEmail;

    @Value("${admin.password:Amin@123}")
    private String adminPassword;

    @Value("${demo.seed.user.email:mdsadiqueamin721786@gmail.com}")
    private String testUserEmail;

    @Value("${demo.seed.user.phone:9318302850}")
    private String testUserPhone;

    @Value("${demo.seed.user.name:Sadique Amin}")
    private String testUserName;

    @Value("${demo.seed.user.password:Amin@123}")
    private String testUserPassword;

    @Override
    public void run(String... args) throws Exception {
        String cleanAdminEmail = (adminEmail != null && !adminEmail.isBlank())
                ? adminEmail.trim().toLowerCase() : "entitykart@gmail.com";
        String cleanAdminPass = (adminPassword != null && !adminPassword.isBlank())
                ? adminPassword : "Amin@123";

        // 1. Seed or update the SINGLE Admin user
        UserEntity admin = userRepository.findByEmail(cleanAdminEmail).orElseGet(UserEntity::new);
        boolean isNewAdmin = (admin.getId() == null);

        if (isNewAdmin) {
            admin.setName("EntityKart Admin");
            admin.setEmail(cleanAdminEmail);
            admin.setPassword(passwordEncoder.encode(cleanAdminPass));
            admin.setGender("Other");
            admin.setContactNum("+91 9999999999");
            admin.setProfilePicURL("https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150");
            admin.setCreatedAt(LocalDateTime.now());
        } else {
            if (admin.getProfilePicURL() == null || admin.getProfilePicURL().isBlank()) {
                admin.setProfilePicURL("https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150");
            }
        }
        admin.setRole("ADMIN");
        admin.setActive(true);
        userRepository.save(admin);
        log.info("Ensured single admin account: {}", admin.getEmail());

        // 2. Seed designated test customer account ONLY if it doesn't already exist in database
        String cleanTestEmail = (testUserEmail != null && !testUserEmail.isBlank())
                ? testUserEmail.trim().toLowerCase() : "mdsadiqueamin721786@gmail.com";
        String cleanTestPhone = (testUserPhone != null && !testUserPhone.isBlank())
                ? testUserPhone.trim() : "9318302850";
        String formattedPhone = cleanTestPhone;

        UserEntity testCustomer = seedOrUpdateUser(cleanTestEmail, testUserName, testUserPassword, "Male", formattedPhone);

        // 3. Seed initial addresses for test customer ONLY if none exist
        seedAddressesForUser(testCustomer, formattedPhone);

        userService.clearAllFailedAttempts();
        log.info("User database seeder completed successfully. Designated test identity verified.");
    }

    private UserEntity seedOrUpdateUser(String email, String name, String password, String gender, String phone) {
        String cleanEmail = email.trim().toLowerCase();
        Optional<UserEntity> existingOpt = userRepository.findByEmail(cleanEmail);
        if (existingOpt.isPresent()) {
            return existingOpt.get();
        }
        UserEntity user = new UserEntity();
        user.setName(name);
        user.setEmail(cleanEmail);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole("USER");
        user.setActive(true);
        user.setGender(gender);
        user.setContactNum(phone);
        user.setCreatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    private void seedAddressesForUser(UserEntity user, String phone) {
        List<AddressEntity> existing = addressRepository.findByUserId(user.getId());
        if (existing.isEmpty()) {
            AddressEntity addr1 = new AddressEntity(null, user.getId(), user.getName(), phone,
                    "Flat 402, Royal Residency, Bailey Road", "Patna", "Bihar", "800001", true);
            AddressEntity addr2 = new AddressEntity(null, user.getId(), user.getName(), phone,
                    "Tech Park Phase 2, Whitefield", "Bangalore", "Karnataka", "560066", false);
            addressRepository.saveAll(List.of(addr1, addr2));
            log.info("Seeded 2 distributed addresses for designated test customer {}", user.getEmail());
        }
    }
}
