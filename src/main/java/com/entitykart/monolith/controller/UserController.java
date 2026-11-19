package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.response.UserDTO;
import com.entitykart.monolith.dto.request.LoginRequest;
import com.entitykart.monolith.dto.response.LoginResponse;
import com.entitykart.monolith.dto.response.UserSessionDTO;
import com.entitykart.monolith.entity.RefreshTokenEntity;
import com.entitykart.monolith.service.UserService;
import com.entitykart.monolith.service.JwtService;
import com.entitykart.monolith.service.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(UserController.class);

    private final UserService userService;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;
    private final com.entitykart.monolith.service.CloudinaryService cloudinaryService;

    @PostMapping("/register")
    public UserDTO register(@Valid @RequestBody UserDTO userDTO) {
        return userService.register(userDTO);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest loginRequest,
                               HttpServletRequest httpRequest) {
        LoginResponse response = userService.login(loginRequest);

        if (Boolean.TRUE.equals(loginRequest.getRememberMe())) {
            String userAgent   = httpRequest.getHeader("User-Agent");
            String ipAddress   = httpRequest.getRemoteAddr();
            String fingerprint = httpRequest.getHeader("X-Device-Fingerprint");
            String rawRefresh  = refreshTokenService.createRefreshToken(
                    response.getUserId(), userAgent, ipAddress,
                    fingerprint != null ? fingerprint : "unknown", true);
            response.setRefreshToken(rawRefresh);
        }

        return response;
    }

    @PostMapping("/refresh-token")
    public LoginResponse refreshToken(@RequestBody Map<String, String> body) {
        String rawToken = body.get("refreshToken");
        if (rawToken == null || rawToken.isBlank()) {
            throw new RuntimeException("refreshToken is required");
        }

        RefreshTokenEntity tokenEntity = refreshTokenService.validateAndGet(rawToken);
        Long userId = tokenEntity.getUserId();

        var userDTO = userService.getUserById(userId);
        String newAccessToken = jwtService.generateToken(userId, userDTO.getEmail(), userDTO.getRole());
        long expiresIn = jwtService.getExpiration();

        LoginResponse response = new LoginResponse(
                newAccessToken, userId, userDTO.getName(), userDTO.getEmail(),
                userDTO.getRole(), userDTO.getProfilePicURL(), expiresIn);
        response.setRefreshToken(rawToken);
        return response;
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String identifier,
            @RequestParam(required = false, defaultValue = "EMAIL") String channel) {
        String target = (identifier != null && !identifier.isBlank()) ? identifier : email;
        userService.forgotPassword(target, channel);
        String channelDesc = "WHATSAPP".equalsIgnoreCase(channel) ? "registered phone via WhatsApp" :
                             "SMS".equalsIgnoreCase(channel) ? "registered phone via SMS" : "registered email address";
        return ResponseEntity.ok(Map.of("message", "Password reset OTP sent to your " + channelDesc));
    }

    @PostMapping("/upload-avatar")
    public ResponseEntity<Map<String, String>> uploadAvatar(@RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        try {
            String url = cloudinaryService.uploadAvatar(file);
            return ResponseEntity.ok(Map.of("url", url));
        } catch (Exception e) {
            log.warn("Cloudinary avatar upload encountered issue: {}, attempting data-url fallback", e.getMessage());
            try {
                byte[] bytes = file.getBytes();
                String base64 = java.util.Base64.getEncoder().encodeToString(bytes);
                String contentType = file.getContentType() != null && !file.getContentType().isBlank()
                        ? file.getContentType() : "image/jpeg";
                String dataUrl = "data:" + contentType + ";base64," + base64;
                return ResponseEntity.ok(Map.of("url", dataUrl));
            } catch (Exception ex) {
                log.error("Avatar upload fallback failed: {}", ex.getMessage());
                return ResponseEntity.status(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR)
                        .body(Map.of("error", e.getMessage()));
            }
        }
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@RequestBody Map<String, String> body) {
        String token       = body.get("token");
        String newPassword = body.get("newPassword");
        userService.resetPassword(token, newPassword);
        return ResponseEntity.ok(Map.of("message", "Password has been reset successfully"));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(
            @RequestHeader("X-Customer-Id") Long userId,
            @RequestBody Map<String, String> body) {
        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");
        userService.changePassword(userId, oldPassword, newPassword);
        return ResponseEntity.ok(Map.of("message", "Password changed successfully"));
    }

    @GetMapping("/sessions")
    public List<UserSessionDTO> getActiveSessions(
            @RequestHeader("X-Customer-Id") Long userId) {
        return refreshTokenService.getActiveSessions(userId);
    }

    @DeleteMapping("/sessions/{sessionId}")
    public void revokeSession(
            @PathVariable Long sessionId,
            @RequestHeader("X-Customer-Id") Long userId) {
        refreshTokenService.revokeSessionById(sessionId, userId);
    }

    @DeleteMapping("/sessions")
    public void revokeAllSessions(@RequestHeader("X-Customer-Id") Long userId) {
        refreshTokenService.revokeAllSessionsForUser(userId);
        log.info("All sessions revoked for userId={}", userId);
    }

    @GetMapping("/all")
    public Page<UserDTO> getAllUsers(
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole,
            Pageable pageable) {
        if (!"ADMIN".equalsIgnoreCase(loggedInUserRole)) {
            throw new RuntimeException("Access denied: Admin role required");
        }
        return userService.getAllUsers(pageable);
    }

    @GetMapping("/profile")
    public UserDTO getProfile(
            @RequestParam(value = "userId", required = false) Long paramUserId,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInUserId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole) {
        Long targetId = paramUserId != null ? paramUserId : loggedInUserId;
        if (targetId == null) {
            throw new RuntimeException("User ID is required");
        }
        if (loggedInUserId != null && !targetId.equals(loggedInUserId) && !"ADMIN".equalsIgnoreCase(loggedInUserRole)) {
            throw new RuntimeException("Access denied: Unauthorized to view this profile");
        }
        return userService.getUserById(targetId);
    }

    @GetMapping("/{id}")
    public UserDTO getUserById(
            @PathVariable Long id,
            @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInUserId,
            @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole) {
        if (loggedInUserId != null && !id.equals(loggedInUserId) && !"ADMIN".equalsIgnoreCase(loggedInUserRole)) {
            throw new RuntimeException("Access denied: Unauthorized to view this profile");
        }
        return userService.getUserById(id);
    }

    @RequestMapping(value = "/{id}", method = {RequestMethod.PATCH, RequestMethod.PUT})
    public UserDTO updateUser(@PathVariable Long id,
                              @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInUserId,
                              @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole,
                              @RequestBody UserDTO userDTO) {
        boolean isAdmin = "ADMIN".equalsIgnoreCase(loggedInUserRole);
        if (loggedInUserId != null && !id.equals(loggedInUserId) && !isAdmin) {
            throw new RuntimeException("Unauthorized to update this profile");
        }
        return userService.updateUser(id, userDTO, isAdmin);
    }

    @PatchMapping("/{id}/restore")
    public void restoreUser(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        if (!"ADMIN".equalsIgnoreCase(loggedInUserRole)) {
            throw new RuntimeException("Access denied: Admin role required");
        }
        userService.restoreUser(id);
    }

    @DeleteMapping("/{id}")
    public void deleteUser(@PathVariable Long id,
                           @RequestHeader(value = "X-Customer-Id", required = false) Long loggedInUserId,
                           @RequestHeader(value = "X-User-Role",   required = false) String loggedInUserRole) {
        if (loggedInUserId != null && !id.equals(loggedInUserId) && !"ADMIN".equalsIgnoreCase(loggedInUserRole)) {
            throw new RuntimeException("Unauthorized to delete this account");
        }
        userService.deleteUser(id);
    }

    @PostMapping("/deactivate")
    public void deactivateAccount(@RequestHeader("X-Customer-Id") Long userId) {
        userService.deleteUser(userId);
    }

    @PatchMapping("/{id}/toggle-status")
    public UserDTO toggleUserStatus(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        if (!"ADMIN".equalsIgnoreCase(loggedInUserRole)) {
            throw new RuntimeException("Access denied: Admin role required");
        }
        return userService.toggleUserStatus(id);
    }

    @GetMapping("/stats")
    public Map<String, Object> getUserStats(
            @RequestHeader(value = "X-User-Role", required = false) String loggedInUserRole) {
        if (!"ADMIN".equalsIgnoreCase(loggedInUserRole)) {
            throw new RuntimeException("Access denied: Admin role required");
        }
        return userService.getUserStats();
    }
}
