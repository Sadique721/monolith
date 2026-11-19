package com.entitykart.monolith.repository;

import com.entitykart.monolith.entity.AddressEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AddressRepository extends JpaRepository<AddressEntity, Long> {
    List<AddressEntity> findByUserId(Long userId);
    void deleteByUserIdAndId(Long userId, Long addressId);

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true, flushAutomatically = true)
    @org.springframework.data.jpa.repository.Query(value = "UPDATE addresses SET deleted = true, deleted_at = NOW() WHERE user_id = :userId", nativeQuery = true)
    void softDeleteByUserId(@org.springframework.data.repository.query.Param("userId") Long userId);

    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true, flushAutomatically = true)
    @org.springframework.data.jpa.repository.Query(value = "UPDATE addresses SET deleted = false, deleted_at = NULL WHERE user_id = :userId", nativeQuery = true)
    void restoreByUserId(@org.springframework.data.repository.query.Param("userId") Long userId);

    @org.springframework.data.jpa.repository.Query("SELECT COUNT(DISTINCT a.city) FROM AddressEntity a")
    long countDistinctCities();
}
