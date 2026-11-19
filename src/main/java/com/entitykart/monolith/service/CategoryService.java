package com.entitykart.monolith.service;

import com.entitykart.monolith.dto.response.CategoryDTO;
import com.entitykart.monolith.entity.CategoryEntity;
import com.entitykart.monolith.entity.SubCategoryEntity;
import com.entitykart.monolith.event.CategoryUpdatedEvent;
import com.entitykart.monolith.repository.CategoryRepository;
import com.entitykart.monolith.repository.SubCategoryRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final SubCategoryRepository subCategoryRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<CategoryEntity> getAllCategories() {
        return categoryRepository.findAll();
    }

    @Transactional
    public CategoryEntity createCategory(CategoryEntity category) {
        if (category.getCategoryName() == null || category.getCategoryName().trim().isEmpty()) {
            throw new IllegalArgumentException("Category name is required");
        }
        return categoryRepository.save(category);
    }

    @Transactional
    public CategoryEntity updateCategory(Long id, CategoryDTO dto) {
        CategoryEntity category = categoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Category not found: " + id));

        if (dto.getCategoryName() != null) {
            category.setCategoryName(dto.getCategoryName());
        }
        if (dto.getActive() != null) {
            category.setActive(dto.getActive());
        }

        CategoryEntity saved = categoryRepository.save(category);
        CategoryUpdatedEvent event = new CategoryUpdatedEvent(
                saved.getCategoryId(),
                saved.getCategoryName(),
                saved.getActive(),
                LocalDateTime.now());
        eventPublisher.publishEvent(event);

        return saved;
    }

    @Transactional
    public SubCategoryEntity createSubCategory(Long categoryId, SubCategoryEntity subCategory) {
        if (!categoryRepository.existsById(categoryId)) {
            throw new RuntimeException("Category not found: " + categoryId);
        }

        subCategory.setCategoryId(categoryId);
        if (subCategory.getActive() == null) {
            subCategory.setActive(true);
        }
        return subCategoryRepository.save(subCategory);
    }

    @Transactional(readOnly = true)
    public List<SubCategoryEntity> getSubCategories(Long categoryId) {
        return subCategoryRepository.findByCategoryId(categoryId);
    }

    @Transactional
    public void deleteCategory(Long id) {
        CategoryEntity category = categoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Category not found: " + id));
        category.setDeleted(true);
        category.setDeletedAt(java.time.LocalDateTime.now());
        category.setActive(false);
        categoryRepository.save(category);

        List<SubCategoryEntity> subs = subCategoryRepository.findByCategoryId(id);
        if (subs != null && !subs.isEmpty()) {
            for (SubCategoryEntity s : subs) {
                s.setDeleted(true);
                s.setDeletedAt(java.time.LocalDateTime.now());
                s.setActive(false);
                subCategoryRepository.save(s);
            }
        }
    }

    @Transactional
    public SubCategoryEntity updateSubCategory(Long categoryId, Long subId, SubCategoryEntity dto) {
        SubCategoryEntity subCategory = subCategoryRepository.findById(subId)
                .orElseThrow(() -> new RuntimeException("Sub-category not found: " + subId));
        if (!subCategory.getCategoryId().equals(categoryId)) {
            throw new RuntimeException("Sub-category does not belong to category: " + categoryId);
        }
        if (dto.getChildCategory() != null && !dto.getChildCategory().trim().isEmpty()) {
            subCategory.setChildCategory(dto.getChildCategory().trim());
        }
        if (dto.getActive() != null) {
            subCategory.setActive(dto.getActive());
        }
        return subCategoryRepository.save(subCategory);
    }

    @Transactional
    public void deleteSubCategory(Long categoryId, Long subId) {
        SubCategoryEntity subCategory = subCategoryRepository.findById(subId)
                .orElseThrow(() -> new RuntimeException("Sub-category not found: " + subId));
        if (!subCategory.getCategoryId().equals(categoryId)) {
            throw new RuntimeException("Sub-category does not belong to category: " + categoryId);
        }
        subCategory.setDeleted(true);
        subCategory.setDeletedAt(java.time.LocalDateTime.now());
        subCategory.setActive(false);
        subCategoryRepository.save(subCategory);
    }
}
