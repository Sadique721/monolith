package com.entitykart.monolith.service;

import com.entitykart.monolith.event.UserCreatedEvent;
import com.entitykart.monolith.event.PasswordResetEvent;
import com.entitykart.monolith.util.HashUtils;
import com.entitykart.monolith.validation.PasswordValidator;
import com.entitykart.monolith.dto.response.UserDTO;
import com.entitykart.monolith.dto.request.LoginRequest;
import com.entitykart.monolith.dto.response.LoginResponse;
import com.entitykart.monolith.entity.UserEntity;
import com.entitykart.monolith.repository.UserRepository;
import com.entitykart.monolith.repository.AddressRepository;
import com.entitykart.monolith.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final NotificationService notificationService;

    private final java.util.concurrent.ConcurrentHashMap<String, FailedLoginAttempts> failedAttempts = new java.util.concurrent.ConcurrentHashMap<>();

    private static class FailedLoginAttempts {
        int count;
        LocalDateTime lastAttempt;
        LocalDateTime lockedUntil;
    }

    private void checkBruteForceLock(String email) {
        FailedLoginAttempts attempts = failedAttempts.get(email.toLowerCase());
        if (attempts != null && attempts.lockedUntil != null && attempts.lockedUntil.isAfter(LocalDateTime.now())) {
            long remainingMins = java.time.Duration.between(LocalDateTime.now(), attempts.lockedUntil).toMinutes();
            throw new RuntimeException("Account temporarily locked due to multiple failed login attempts. Try again in " 
                + (remainingMins <= 0 ? 1 : remainingMins) + " minute" + (remainingMins == 1 ? "" : "s") + ".");
        }
    }

    public void recordLoginSuccess(String email) {
        if (email != null) {
            failedAttempts.remove(email.trim().toLowerCase());
        }
    }

    public void clearAllFailedAttempts() {
        failedAttempts.clear();
        log.info("All in-memory failed login attempts cleared.");
    }

    public void resetBruteForceLock(String email) {
        if (email != null) {
            failedAttempts.remove(email.trim().toLowerCase());
        }
    }

    private void recordLoginFailure(String email) {
        failedAttempts.compute(email.toLowerCase(), (k, v) -> {
            if (v == null) {
                v = new FailedLoginAttempts();
                v.count = 1;
                v.lastAttempt = LocalDateTime.now();
            } else {
                if (v.lastAttempt.plusMinutes(15).isBefore(LocalDateTime.now())) {
                    v.count = 1;
                } else {
                    v.count++;
                }
                v.lastAttempt = LocalDateTime.now();
            }

            if (v.count >= 10) {
                v.lockedUntil = LocalDateTime.now().plusMinutes(15);
                log.warn("Account {} locked due to 10 failed login attempts.", k);
            }
            return v;
        });
    }

    @Transactional
    public UserDTO register(UserDTO dto) {
        if (dto.getEmail() == null || dto.getEmail().isBlank()) {
            throw new RuntimeException("Email is required");
        }

        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new RuntimeException("User already exists with email: " + dto.getEmail());
        }

        String cleanContact = null;
        if (dto.getContactNum() != null && !dto.getContactNum().trim().isEmpty()) {
            cleanContact = dto.getContactNum().trim().replaceAll("[^0-9]", "");
            if (cleanContact.length() > 10) {
                cleanContact = cleanContact.substring(cleanContact.length() - 10);
            }
            if (userRepository.existsByContactNum(cleanContact) || userRepository.existsByContactNum(dto.getContactNum().trim())) {
                throw new RuntimeException("User already exists with phone number: " + dto.getContactNum());
            }
        }

        if (dto.getPassword() == null || dto.getPassword().trim().isEmpty()) {
            throw new RuntimeException("Password is required");
        }

        PasswordValidator.validate(dto.getPassword());

        UserEntity user = new UserEntity();
        user.setName(dto.getName());
        user.setEmail(dto.getEmail());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole("USER");
        user.setActive(true);
        user.setGender(dto.getGender());
        user.setContactNum(cleanContact != null ? cleanContact : dto.getContactNum());
        user.setProfilePicURL(dto.getProfilePicURL());

        UserEntity saved = userRepository.save(user);

        UserCreatedEvent event = new UserCreatedEvent(
                saved.getId(),
                saved.getName(),
                saved.getEmail(),
                saved.getRole(),
                saved.getProfilePicURL());
        try {
            eventPublisher.publishEvent(event);
            log.info("UserCreatedEvent published via ApplicationEventPublisher for userId={}", saved.getId());
        } catch (Exception e) {
            log.error("Failed to publish UserCreatedEvent for userId={}: {}", saved.getId(), e.getMessage());
        }

        return userMapper.toDTO(saved);
    }

    public LoginResponse login(LoginRequest request) {
        String email = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
        String password = request.getPassword() != null ? request.getPassword().trim() : "";

        checkBruteForceLock(email);

        UserEntity user;
        try {
            user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("No account found with this email address."));

            if (!user.isActive() || user.isDeleted()) {
                throw new RuntimeException("User account is inactive or deleted. Please contact customer support.");
            }

            if (!passwordEncoder.matches(password, user.getPassword())) {
                throw new RuntimeException("Incorrect password. Please verify your password.");
            }
        } catch (Exception e) {
            recordLoginFailure(email);
            throw e;
        }

        recordLoginSuccess(email);
        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRole());

        return new LoginResponse(token, user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getProfilePicURL(), jwtService.getExpiration());
    }

    @Transactional
    public LoginResponse loginOrRegisterWithGoogle(String email, String name, String pictureUrl) {
        String cleanEmail = email != null ? email.trim().toLowerCase() : "";
        if (cleanEmail.isBlank()) {
            throw new RuntimeException("Email is required for Google login");
        }

        UserEntity user = userRepository.findByEmail(cleanEmail).orElse(null);
        if (user == null) {
            user = new UserEntity();
            user.setEmail(cleanEmail);
            user.setName(name != null && !name.isBlank() ? name.trim() : cleanEmail.split("@")[0]);
            user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString() + "!EntityKart2026"));
            user.setRole("USER");
            user.setActive(true);
            user.setProfilePicURL(pictureUrl != null ? pictureUrl : "");
            user = userRepository.save(user);

            try {
                UserCreatedEvent event = new UserCreatedEvent(
                        user.getId(),
                        user.getName(),
                        user.getEmail(),
                        user.getRole(),
                        user.getProfilePicURL());
                eventPublisher.publishEvent(event);
                log.info("New Google user registered & UserCreatedEvent published for email={}", cleanEmail);
            } catch (Exception e) {
                log.warn("Could not publish UserCreatedEvent for Google user: {}", e.getMessage());
            }
        } else {
            if (!user.isActive()) {
                throw new RuntimeException("User account is inactive. Please contact support.");
            }
            if ((user.getProfilePicURL() == null || user.getProfilePicURL().isBlank()) && pictureUrl != null && !pictureUrl.isBlank()) {
                user.setProfilePicURL(pictureUrl);
                user = userRepository.save(user);
            }
        }

        resetBruteForceLock(cleanEmail);
        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRole());
        return new LoginResponse(token, user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getProfilePicURL(), jwtService.getExpiration());
    }

    @Transactional(rollbackFor = Exception.class)
    public void forgotPassword(String identifier) {
        forgotPassword(identifier, "EMAIL");
    }

    @Transactional(rollbackFor = Exception.class)
    public void forgotPassword(String identifier, String channel) {
        if (identifier == null || identifier.isBlank()) {
            throw new RuntimeException("Email or phone number is required");
        }

        String target = identifier.trim();
        UserEntity user = null;
        if (target.contains("@")) {
            user = userRepository.findByEmail(target).orElse(null);
        } else {
            user = userRepository.findByContactNum(target).orElse(null);
            if (user == null) {
                String digits = target.replaceAll("[^0-9]", "");
                String last10 = digits.length() > 10 ? digits.substring(digits.length() - 10) : digits;
                user = userRepository.findByContactNum(last10).orElse(null);
            }
            if (user == null) {
                user = userRepository.findAllByContactNum(target).stream().findFirst().orElse(null);
            }
        }

        if (user == null) {
            log.warn("Forgot-password request for unknown user identifier: {}", identifier);
            if (target.contains("@")) {
                throw new RuntimeException("No account found with this email address.");
            } else {
                throw new RuntimeException("No account found with this phone number.");
            }
        }

        // Generate clean 6-digit numeric OTP
        String otp = String.format("%06d", new java.util.Random().nextInt(900000) + 100000);
        String hashedToken = HashUtils.sha256(otp);

        user.setResetToken(hashedToken);
        user.setResetTokenExpiry(LocalDateTime.now().plusMinutes(15));
        userRepository.save(user);

        String phone = user.getContactNum() != null && !user.getContactNum().isBlank() ? user.getContactNum() : (target != null && target.matches(".*\\d{10}.*") ? target : null);
        String channelUpper = (channel != null && !channel.isBlank()) ? channel.toUpperCase() : "ALL";

        if (("WHATSAPP".equals(channelUpper) || "SMS".equals(channelUpper)) && (phone == null || phone.isBlank())) {
            throw new RuntimeException("No mobile number associated with account '" + identifier + "'. Please choose 'Via Email' for password recovery.");
        }

        notificationService.sendOtpAlert(phone, user.getEmail(), user.getName(), otp, channelUpper, "Password Reset");
        log.info("Dispatched password reset OTP via channel={} to phone={}, email={} for userId={}", channelUpper, phone, user.getEmail(), user.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(String token, String newPassword) {
        if (token == null || token.isBlank()) {
            throw new RuntimeException("Reset token or OTP is required");
        }

        String trimmed = token.trim();
        String hashedToken = HashUtils.sha256(trimmed);
        UserEntity user = userRepository.findByResetToken(hashedToken)
                .or(() -> userRepository.findByResetToken(trimmed))
                .orElseThrow(() -> new RuntimeException("Invalid or expired reset code. Please check the code and try again."));

        if (user.getResetTokenExpiry() == null || user.getResetTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Reset code has expired. Please request a new OTP.");
        }

        PasswordValidator.validate(newPassword);

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);

        // Security Notification (Dual Email + SMS)
        notificationService.handleSecurityAlert(user.getId(), user.getEmail(), user.getName(),
                "Password Reset Successful",
                "Your EntityKart account password was recently reset. If this was not you, please contact support immediately.");
    }

    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        if (userId == null) {
            throw new RuntimeException("User ID is required");
        }
        if (oldPassword == null || oldPassword.isBlank()) {
            throw new RuntimeException("Current password is required");
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new RuntimeException("New password is required");
        }
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new RuntimeException("Current password does not match");
        }

        PasswordValidator.validate(newPassword);
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        // Security Notification (Dual Email + SMS)
        notificationService.handleSecurityAlert(user.getId(), user.getEmail(), user.getName(),
                "Password Changed",
                "Your EntityKart account password was successfully changed from your account settings.");
        log.info("Password changed successfully for userId={}", userId);
    }

    @Transactional(readOnly = true)
    public Page<UserDTO> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable)
                .map(userMapper::toDTO);
    }

    @Transactional(readOnly = true)
    public UserDTO getUserById(Long id) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
        return userMapper.toDTO(user);
    }

    @Transactional(readOnly = true)
    public UserEntity getUserEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
    }

    @Transactional
    public UserDTO updateUser(Long id, UserDTO dto) {
        return updateUser(id, dto, false);
    }

    @Transactional
    public UserDTO updateUser(Long id, UserDTO dto, boolean isAdminCaller) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        if (dto.getEmail() != null && !dto.getEmail().isBlank()) {
            if (!user.getEmail().equalsIgnoreCase(dto.getEmail()) && userRepository.existsByEmail(dto.getEmail())) {
                throw new RuntimeException("Email already in use: " + dto.getEmail());
            }
            user.setEmail(dto.getEmail());
        }

        if (dto.getName() != null && !dto.getName().isBlank()) {
            user.setName(dto.getName());
        }
        if (dto.getPassword() != null && !dto.getPassword().trim().isEmpty()) {
            PasswordValidator.validate(dto.getPassword());
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }
        if (isAdminCaller && dto.getRole() != null) {
            user.setRole(dto.getRole());
        }
        if (isAdminCaller && dto.getActive() != null) {
            user.setActive(dto.getActive());
        }
        if (dto.getGender() != null) {
            user.setGender(dto.getGender());
        }
        if (dto.getContactNum() != null && !dto.getContactNum().isBlank()) {
            String incomingRaw = dto.getContactNum().trim();
            String cleanContact = incomingRaw.replaceAll("[^0-9]", "");
            if (cleanContact.length() > 10) {
                cleanContact = cleanContact.substring(cleanContact.length() - 10);
            }
            String existingClean = user.getContactNum() != null ? user.getContactNum().replaceAll("[^0-9]", "") : "";
            if (existingClean.length() > 10) {
                existingClean = existingClean.substring(existingClean.length() - 10);
            }
            if (!cleanContact.equals(existingClean)) {
                if (userRepository.existsByContactNumAndIdNot(cleanContact, user.getId())
                        || userRepository.existsByContactNumAndIdNot(incomingRaw, user.getId())) {
                    throw new RuntimeException("Phone number already in use: " + dto.getContactNum());
                }
            }
            user.setContactNum(cleanContact);
        }
        if (dto.getProfilePicURL() != null) {
            user.setProfilePicURL(dto.getProfilePicURL());
        }

        UserEntity saved = userRepository.save(user);
        return userMapper.toDTO(saved);
    }

    @Transactional
    public void deleteUser(Long id) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
        user.setActive(false);
        user.setDeleted(true);
        user.setDeletedAt(java.time.LocalDateTime.now());
        userRepository.save(user);

        // Cascade soft delete to user's saved addresses
        addressRepository.softDeleteByUserId(id);
    }

    @Transactional
    public void restoreUser(Long id) {
        userRepository.restoreUserById(id);
        addressRepository.restoreByUserId(id);
    }

    @Transactional
    public UserDTO toggleUserStatus(Long id) {
        UserEntity user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
        user.setActive(!user.isActive());
        UserEntity saved = userRepository.save(user);
        return userMapper.toDTO(saved);
    }

    @Transactional(readOnly = true)
    public java.util.Map<String, Object> getUserStats() {
        java.util.Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("totalUsers", userRepository.count());
        stats.put("totalAdmins", userRepository.countByRole("ADMIN"));
        stats.put("totalActive", userRepository.countByActive(true));
        stats.put("totalSellers", userRepository.countByRole("SELLER"));
        stats.put("totalCities", addressRepository.countDistinctCities());
        return stats;
    }
}
