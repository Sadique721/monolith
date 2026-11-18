package com.entitykart.monolith.unit;

import com.entitykart.monolith.dto.response.ProductDTO;
import com.entitykart.monolith.entity.ProductEntity;
import com.entitykart.monolith.entity.ProductImageEntity;
import com.entitykart.monolith.entity.ProductVariantEntity;
import com.entitykart.monolith.mapper.ProductMapper;
import com.entitykart.monolith.repository.CategoryRepository;
import com.entitykart.monolith.repository.ProductImageRepository;
import com.entitykart.monolith.repository.ProductRepository;
import com.entitykart.monolith.repository.ProductVariantRepository;
import com.entitykart.monolith.repository.ReviewRepository;
import com.entitykart.monolith.repository.SubCategoryRepository;
import com.entitykart.monolith.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ProductVariantAndGalleryTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private SubCategoryRepository subCategoryRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ProductImageRepository productImageRepository;

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Spy
    private ProductMapper productMapper = new ProductMapper();

    @InjectMocks
    private ProductService productService;

    private ProductEntity product;

    @BeforeEach
    void setUp() {
        product = new ProductEntity();
        product.setProductId(1L);
        product.setProductName("Apple iPhone 15 Pro");
        product.setPrice(new BigDecimal("134900.00"));
        product.setMrp(new BigDecimal("144900.00"));
        product.setStockQuantity(25);
        product.setMainImageURL("https://images.unsplash.com/photo-iphone.jpg");
    }

    @Test
    @DisplayName("Product Detail: Multi-image gallery and variant matrix are enriched on product fetch")
    void testProductEnrichedWithGalleryAndVariants() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        ProductImageEntity img1 = new ProductImageEntity();
        img1.setImageId(101L);
        img1.setProductId(1L);
        img1.setImageUrl("https://images.unsplash.com/photo-iphone-angle1.jpg");
        img1.setDisplayOrder(1);
        img1.setIsPrimary(true);

        ProductImageEntity img2 = new ProductImageEntity();
        img2.setImageId(102L);
        img2.setProductId(1L);
        img2.setImageUrl("https://images.unsplash.com/photo-iphone-angle2.jpg");
        img2.setDisplayOrder(2);
        img2.setIsPrimary(false);

        when(productImageRepository.findByProductIdOrderByDisplayOrderAsc(1L))
                .thenReturn(List.of(img1, img2));

        ProductVariantEntity var1 = new ProductVariantEntity();
        var1.setVariantId(501L);
        var1.setProductId(1L);
        var1.setSku("IPHONE15P-256-BLK");
        var1.setVariantName("256GB / Space Black");
        var1.setPrice(new BigDecimal("134900.00"));
        var1.setStockQuantity(15);

        ProductVariantEntity var2 = new ProductVariantEntity();
        var2.setVariantId(502L);
        var2.setProductId(1L);
        var2.setSku("IPHONE15P-512-BLU");
        var2.setVariantName("512GB / Deep Blue");
        var2.setPrice(new BigDecimal("154900.00"));
        var2.setStockQuantity(10);

        when(productVariantRepository.findByProductId(1L))
                .thenReturn(List.of(var1, var2));

        ProductDTO result = productService.getProduct(1L);

        assertNotNull(result);
        assertEquals(2, result.getImages().size());
        assertEquals("https://images.unsplash.com/photo-iphone-angle1.jpg", result.getImages().get(0).getImageUrl());

        assertEquals(2, result.getVariants().size());
        assertEquals("IPHONE15P-256-BLK", result.getVariants().get(0).getSku());
        assertEquals("512GB / Deep Blue", result.getVariants().get(1).getVariantName());
    }
}
