package com.entitykart.monolith.controller;

import com.entitykart.monolith.dto.response.CategoryDTO;
import com.entitykart.monolith.entity.CategoryEntity;
import com.entitykart.monolith.entity.SubCategoryEntity;
import com.entitykart.monolith.service.CategoryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public List<CategoryEntity> getAllCategories() {
        return categoryService.getAllCategories();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public CategoryEntity createCategory(@RequestBody CategoryEntity category) {
        return categoryService.createCategory(category);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @RequestMapping(value = "/{id}", method = {RequestMethod.PATCH, RequestMethod.PUT})
    public CategoryEntity updateCategory(@PathVariable Long id, @RequestBody CategoryDTO categoryDTO) {
        return categoryService.updateCategory(id, categoryDTO);
    }

    @GetMapping("/{categoryId}/sub-categories")
    public List<SubCategoryEntity> getSubCategories(@PathVariable Long categoryId) {
        return categoryService.getSubCategories(categoryId);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{categoryId}/sub-categories")
    public SubCategoryEntity createSubCategory(
            @PathVariable Long categoryId,
            @RequestBody SubCategoryEntity subCategory) {
        return categoryService.createSubCategory(categoryId, subCategory);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{categoryId}/sub-categories/{subId}")
    public SubCategoryEntity updateSubCategory(
            @PathVariable Long categoryId,
            @PathVariable Long subId,
            @RequestBody SubCategoryEntity subCategory) {
        return categoryService.updateSubCategory(categoryId, subId, subCategory);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public void deleteCategory(@PathVariable Long id) {
        categoryService.deleteCategory(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{categoryId}/sub-categories/{subId}")
    public void deleteSubCategory(@PathVariable Long categoryId, @PathVariable Long subId) {
        categoryService.deleteSubCategory(categoryId, subId);
    }
}
