package com.entitykart.monolith.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import lombok.Data;

@Entity
@Table(name = "sub_categories")
@SQLDelete(sql = "UPDATE sub_categories SET deleted = true, deleted_at = NOW(), active = false WHERE sub_category_id = ?")
@SQLRestriction("deleted = false")
@Data
public class SubCategoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long subCategoryId;

    private String childCategory;
    private Long categoryId;
    private Boolean active;

    @jakarta.persistence.Column(nullable = false)
    private boolean deleted = false;

    private LocalDateTime deletedAt;
}
