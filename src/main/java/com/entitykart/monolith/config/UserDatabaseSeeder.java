package com.entitykart.monolith.config;

import com.entitykart.monolith.entity.UserEntity;
import com.entitykart.monolith.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserDatabaseSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    @org.springframework.beans.factory.annotation.Value("${admin.email:admin@entitykart.com}")
    private String adminEmail;

    @org.springframework.beans.factory.annotation.Value("${admin.password:Sadique@123}")
    private String adminPassword;

    @Override
    public void run(String... args) throws Exception {
        if (adminEmail == null || adminEmail.isBlank()) {
            adminEmail = "admin@entitykart.com";
        }
        if (adminPassword == null || adminPassword.isBlank()) {
            adminPassword = "Sadique@123";
        }

        java.util.Optional<UserEntity> existing = userRepository.findByEmail(adminEmail);
        if (existing.isEmpty()) {
            log.info("Seeding admin user: {}", adminEmail);
            UserEntity user = new UserEntity();
            user.setName("System Admin");
            user.setEmail(adminEmail);
            user.setPassword(passwordEncoder.encode(adminPassword));
            user.setRole("ADMIN");
            user.setActive(true);
            user.setGender("Other");
            user.setContactNum("+91 9999999999");
            user.setProfilePicURL("https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=150");
            user.setCreatedAt(LocalDateTime.now());
            userRepository.save(user);
            log.info("Admin user {} successfully seeded.", adminEmail);
        } else {
            log.info("Admin user {} already exists. Updating password and role to ensure access.", adminEmail);
            UserEntity user = existing.get();
            user.setPassword(passwordEncoder.encode(adminPassword));
            user.setRole("ADMIN");
            user.setActive(true);
            userRepository.save(user);
            log.info("Admin user {} credentials updated successfully.", adminEmail);
        }
    }
}
