package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    boolean existsByEmail(String email);
    Optional<UserEntity> findByEmail(String email);

    boolean existsByContactNum(String contactNum);
    boolean existsByContactNumAndIdNot(String contactNum, Long id);
    Optional<UserEntity> findByContactNum(String contactNum);
    java.util.List<UserEntity> findAllByContactNum(String contactNum);
    Optional<UserEntity> findByResetToken(String resetToken);
    
    long countByRole(String role);
    long countByActive(boolean active);
}

