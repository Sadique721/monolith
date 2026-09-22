package com.entitykart.monolith.config;

import com.entitykart.monolith.entity.AddressEntity;
import com.entitykart.monolith.entity.UserEntity;
import com.entitykart.monolith.repository.AddressRepository;
import com.entitykart.monolith.repository.UserRepository;
import com.entitykart.monolith.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
@org.springframework.core.annotation.Order(1)
@RequiredArgsConstructor
@Slf4j
public class UserDatabaseSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final UserService userService;

    @org.springframework.beans.factory.annotation.Value("${admin.email:entitykart@gmail.com}")
    private String adminEmail;

    @org.springframework.beans.factory.annotation.Value("${admin.password:Amin@123}")
    private String adminPassword;

    @Override
    public void run(String... args) throws Exception {
        if (adminEmail == null || adminEmail.isBlank()) {
            adminEmail = "entitykart@gmail.com";
        }
        if (adminPassword == null || adminPassword.isBlank()) {
            adminPassword = "Amin@123";
        }

        // 1. Seed or update the SINGLE Admin user (entitykart@gmail.com)
        UserEntity admin = userRepository.findByEmail(adminEmail.trim().toLowerCase()).orElseGet(UserEntity::new);
        boolean isNewAdmin = (admin.getId() == null);

        if (isNewAdmin) {
            admin.setName("EntityKart Admin");
            admin.setEmail(adminEmail.trim().toLowerCase());
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setGender("Other");
            admin.setContactNum("+91 9999999999");
            admin.setProfilePicURL("https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150");
            admin.setCreatedAt(LocalDateTime.now());
        } else {
            // Preserve user-configured profile picture, name, phone and password!
            if (admin.getProfilePicURL() == null || admin.getProfilePicURL().isBlank()) {
                admin.setProfilePicURL("https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150");
            }
        }
        admin.setRole("ADMIN");
        admin.setActive(true);
        userRepository.save(admin);
        log.info("Ensured single admin account: {}", admin.getEmail());

        // 2. Seed requested customer accounts ONLY if they don't already exist in database
        UserEntity user1 = seedOrUpdateUser("mdsadiqueamin721786@gmail.com", "Sadique Amin", "Amin@123", "Male", "+91 9318302850");
        UserEntity user2 = seedOrUpdateUser("230223131018@gecpatan.ac.in", "Student User", "Amin@123", "Other", "+91 9876543210");

        // 3. Seed initial addresses ONLY if user has none
        seedAddressesForUser1(user1);
        seedAddressesForUser2(user2);

        userService.clearAllFailedAttempts();
        log.info("User database seeder completed successfully. Existing data preserved.");
    }

    private UserEntity seedOrUpdateUser(String email, String name, String password, String gender, String phone) {
        String cleanEmail = email.trim().toLowerCase();
        Optional<UserEntity> existingOpt = userRepository.findByEmail(cleanEmail);
        if (existingOpt.isPresent()) {
            // Preserve existing user's custom profile picture, password, and details!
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

    private void seedAddressesForUser1(UserEntity user) {
        List<AddressEntity> existing = addressRepository.findByUserId(user.getId());
        if (existing.isEmpty()) {
            AddressEntity addr1 = new AddressEntity(null, user.getId(), user.getName(), "+91 9318302850",
                    "Flat 402, Royal Residency, Bailey Road", "Patna", "Bihar", "800001", true);
            AddressEntity addr2 = new AddressEntity(null, user.getId(), user.getName(), "+91 9318302850",
                    "Tech Park Phase 2, Whitefield", "Bangalore", "Karnataka", "560066", false);
            addressRepository.saveAll(List.of(addr1, addr2));
            log.info("Seeded 2 distributed addresses for {}", user.getEmail());
        }
    }

    private void seedAddressesForUser2(UserEntity user) {
        List<AddressEntity> existing = addressRepository.findByUserId(user.getId());
        if (existing.isEmpty()) {
            AddressEntity addr1 = new AddressEntity(null, user.getId(), user.getName(), "+91 9876543210",
                    "Hostel Block C, Room 204, GEC Campus", "Patan", "Gujarat", "384265", true);
            addressRepository.save(addr1);
            log.info("Seeded 1 distributed address for {}", user.getEmail());
        }
    }
}
