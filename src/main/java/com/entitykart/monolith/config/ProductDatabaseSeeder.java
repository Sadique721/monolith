package com.entitykart.monolith.config;

import com.entitykart.monolith.entity.CategoryEntity;
import com.entitykart.monolith.entity.ProductEntity;
import com.entitykart.monolith.entity.SubCategoryEntity;
import com.entitykart.monolith.repository.CategoryRepository;
import com.entitykart.monolith.repository.ProductRepository;
import com.entitykart.monolith.repository.SubCategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Component
@org.springframework.core.annotation.Order(2)
@RequiredArgsConstructor
@Slf4j
public class ProductDatabaseSeeder implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final SubCategoryRepository subCategoryRepository;
    private final ProductRepository productRepository;

    private static class CategorySpec {
        String name;
        List<String> subCategories;
        List<String> images;

        CategorySpec(String name, List<String> subCategories, List<String> images) {
            this.name = name;
            this.subCategories = subCategories;
            this.images = images;
        }
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        boolean isEmptyCatalog = categoryRepository.count() == 0 && productRepository.count() == 0;

        if (isEmptyCatalog) {
            log.info("Database catalog is empty. Seeding initial categories, subcategories, and products...");
            seedInitialCatalog();
        } else {
            log.info("Catalog already present in database. Preserving existing data without overwrite. Total categories: {}, products: {}",
                    categoryRepository.count(), productRepository.count());
        }

        // Auto-heal any product with broken/404 image url
        productRepository.findAll().forEach(p -> {
            if (p.getMainImageURL() != null && p.getMainImageURL().contains("photo-1627124765138-04f3f1764bc5")) {
                p.setMainImageURL("https://images.unsplash.com/photo-1526170375885-4d8ecf77b99f?w=500");
                productRepository.save(p);
            }
        });
    }

    private void seedInitialCatalog() {

        List<CategorySpec> specs = getCategorySpecs();
        List<ProductEntity> allProducts = new ArrayList<>();
        long globalProdCounter = 1000;

        String[] brands = {
                "AeroTech", "SoundPulse", "LuminaCraft", "UrbanStride", "ApexGear",
                "VeloxPro", "ZenLiving", "TitanCore", "PureOrganics", "OptiFit",
                "HyperSonic", "EleganceVibe", "TerraBreeze", "VoguePrime", "NutriBlend"
        };

        for (CategorySpec spec : specs) {
            CategoryEntity cat = new CategoryEntity();
            cat.setCategoryName(spec.name);
            cat.setActive(true);
            cat.setCreatedAt(LocalDateTime.now());
            cat = categoryRepository.save(cat);

            for (String subName : spec.subCategories) {
                SubCategoryEntity sub = new SubCategoryEntity();
                sub.setChildCategory(subName);
                sub.setCategoryId(cat.getCategoryId());
                sub.setActive(true);
                sub = subCategoryRepository.save(sub);

                // Seed 8 realistic products for each subcategory
                for (int pIdx = 1; pIdx <= 8; pIdx++) {
                    globalProdCounter++;
                    ProductEntity p = new ProductEntity();

                    String brand = brands[(int) (globalProdCounter % brands.length)];
                    String prodName = brand + " " + subName + " " + (pIdx > 1 ? "Edition " + pIdx : "Pro");
                    p.setProductName(prodName);
                    p.setDescription("High quality " + prodName + " engineered for everyday reliability and premium performance in " + spec.name + ". Crafted by " + brand + " with certified materials and modern design.");
                    p.setBrand(brand);

                    double basePrice = calculateBasePrice(spec.name, subName, pIdx);
                    double mrp = Math.round(basePrice * 1.25);
                    p.setPrice(BigDecimal.valueOf(Math.round(basePrice)));
                    p.setMrp(BigDecimal.valueOf(mrp));

                    p.setStockQuantity(15 + (int) ((globalProdCounter * 3) % 85));
                    p.setSku("SKU-" + cat.getCategoryId() + "-" + sub.getSubCategoryId() + "-" + String.format("%04d", globalProdCounter));

                    String img = spec.images.get(pIdx % spec.images.size());
                    p.setMainImageURL(img);
                    p.setCategoryId(cat.getCategoryId());
                    p.setSubCategoryId(sub.getSubCategoryId());
                    p.setSellerId(10L);
                    p.setCreatedAt(LocalDateTime.now());
                    p.setStatus("Available");

                    allProducts.add(p);
                    if (allProducts.size() >= 100) {
                        productRepository.saveAll(allProducts);
                        allProducts.clear();
                    }
                }
            }
        }

        if (!allProducts.isEmpty()) {
            productRepository.saveAll(allProducts);
        }

        log.info("Catalog reseed complete! 10 categories, {} subcategories, and {} products seeded successfully.",
                subCategoryRepository.count(), productRepository.count());
    }

    private double calculateBasePrice(String category, String subcategory, int idx) {
        return switch (category) {
            case "Electronics" -> switch (subcategory) {
                case "Laptops", "Desktop PCs" -> 45000 + (idx * 3500);
                case "Mobiles", "Tablets" -> 15000 + (idx * 2500);
                case "Cameras" -> 28000 + (idx * 4000);
                case "Smart Watches", "Headphones / Earphones" -> 1999 + (idx * 500);
                default -> 699 + (idx * 200);
            };
            case "Fashion" -> switch (subcategory) {
                case "Men's Jackets", "Women's Sarees", "Women's Jewelry", "Men's Watches" -> 1899 + (idx * 400);
                case "Men's Jeans", "Men's Shoes", "Women's Dresses", "Women's Handbags", "Women's Heels / Sandals" -> 1299 + (idx * 250);
                default -> 499 + (idx * 150);
            };
            case "Home & Kitchen" -> switch (subcategory) {
                case "Kitchen Appliances", "Furniture" -> 4500 + (idx * 900);
                case "Cookware", "Bedsheets", "Lighting" -> 1199 + (idx * 300);
                default -> 699 + (idx * 150);
            };
            case "Beauty & Personal Care" -> 399 + (idx * 180);
            case "Grocery" -> 149 + (idx * 60);
            case "Sports & Fitness" -> switch (subcategory) {
                case "Gym Equipment", "Cycling" -> 5500 + (idx * 1200);
                default -> 799 + (idx * 200);
            };
            case "Books & Education" -> 299 + (idx * 90);
            case "Toys & Games" -> switch (subcategory) {
                case "Remote Control Toys" -> 1499 + (idx * 350);
                default -> 599 + (idx * 120);
            };
            case "Automotive" -> switch (subcategory) {
                case "Helmets", "Car Electronics" -> 1899 + (idx * 450);
                default -> 499 + (idx * 150);
            };
            case "Health & Wellness" -> switch (subcategory) {
                case "Medical Devices", "Health Monitors" -> 1699 + (idx * 350);
                default -> 449 + (idx * 100);
            };
            default -> 499 + (idx * 100);
        };
    }

    private List<CategorySpec> getCategorySpecs() {
        List<CategorySpec> list = new ArrayList<>();

        // 1. Electronics
        list.add(new CategorySpec(
                "Electronics",
                List.of(
                        "Mobiles",
                        "Mobile Accessories",
                        "Laptops",
                        "Tablets",
                        "Desktop PCs",
                        "Computer Accessories",
                        "Cameras",
                        "Headphones / Earphones",
                        "Smart Watches",
                        "Power Banks"
                ),
                List.of(
                        "https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=600",
                        "https://images.unsplash.com/photo-1601784551446-20c9e07cdbdb?w=600",
                        "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=600",
                        "https://images.unsplash.com/photo-1561154464-82e9adf32764?w=600",
                        "https://images.unsplash.com/photo-1587829741301-dc798b83add3?w=600",
                        "https://images.unsplash.com/photo-1527864550417-7fd91fc51a46?w=600",
                        "https://images.unsplash.com/photo-1516035069371-29a1b244cc32?w=600",
                        "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=600",
                        "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=600",
                        "https://images.unsplash.com/photo-1609592426867-b5bbd0309995?w=600"
                )
        ));

        // 2. Fashion
        list.add(new CategorySpec(
                "Fashion",
                List.of(
                        "Men's T-Shirts",
                        "Men's Shirts",
                        "Men's Jeans",
                        "Men's Shoes",
                        "Men's Watches",
                        "Men's Jackets",
                        "Women's Dresses",
                        "Women's Sarees",
                        "Women's Tops",
                        "Women's Handbags",
                        "Women's Heels / Sandals",
                        "Women's Jewelry",
                        "Boys Clothing",
                        "Girls Clothing",
                        "Baby Products",
                        "Kids Shoes"
                ),
                List.of(
                        "https://images.unsplash.com/photo-1521572267360-ee0c2909d518?w=600",
                        "https://images.unsplash.com/photo-1596755094514-f87e34085b2c?w=600",
                        "https://images.unsplash.com/photo-1542272604-780c96856592?w=600",
                        "https://images.unsplash.com/photo-1549298916-b41d501d3772?w=600",
                        "https://images.unsplash.com/photo-1522335789203-aabd1fc54bc9?w=600",
                        "https://images.unsplash.com/photo-1551028719-00167b16eac5?w=600",
                        "https://images.unsplash.com/photo-1572804013309-59a88b7e92f1?w=600",
                        "https://images.unsplash.com/photo-1610030469983-98e550d6193c?w=600",
                        "https://images.unsplash.com/photo-1584917865442-de89df76afd3?w=600",
                        "https://images.unsplash.com/photo-1535043934128-cf0b28d52f95?w=600"
                )
        ));

        // 3. Home & Kitchen
        list.add(new CategorySpec(
                "Home & Kitchen",
                List.of(
                        "Kitchen Appliances",
                        "Cookware",
                        "Furniture",
                        "Home Decor",
                        "Bedsheets",
                        "Curtains",
                        "Lighting"
                ),
                List.of(
                        "https://images.unsplash.com/photo-1556911220-e15b29be8c8f?w=600",
                        "https://images.unsplash.com/photo-1583778176476-4a8b02a64c01?w=600",
                        "https://images.unsplash.com/photo-1555041469-a586c61ea9bc?w=600",
                        "https://images.unsplash.com/photo-1513519245088-0e12902e5a38?w=600",
                        "https://images.unsplash.com/photo-1507473885765-e6ed057f782c?w=600"
                )
        ));

        // 4. Beauty & Personal Care
        list.add(new CategorySpec(
                "Beauty & Personal Care",
                List.of(
                        "Makeup",
                        "Skincare",
                        "Hair Care",
                        "Perfumes",
                        "Grooming Kits",
                        "Shaving Products"
                ),
                List.of(
                        "https://images.unsplash.com/photo-1522337360788-8b13dee7a37e?w=600",
                        "https://images.unsplash.com/photo-1571781926291-c477ebfd024b?w=600",
                        "https://images.unsplash.com/photo-1541643600914-78b084683601?w=600",
                        "https://images.unsplash.com/photo-1585238342024-78d387f4a707?w=600"
                )
        ));

        // 5. Grocery
        list.add(new CategorySpec(
                "Grocery",
                List.of(
                        "Rice & Grains",
                        "Snacks",
                        "Beverages",
                        "Cooking Oil",
                        "Spices",
                        "Packaged Food"
                ),
                List.of(
                        "https://images.unsplash.com/photo-1586201375761-83865001e31c?w=600",
                        "https://images.unsplash.com/photo-1563729784474-d77dbb933a9e?w=600",
                        "https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?w=600",
                        "https://images.unsplash.com/photo-1596040033229-a9821ebd058d?w=600"
                )
        ));

        // 6. Sports & Fitness
        list.add(new CategorySpec(
                "Sports & Fitness",
                List.of(
                        "Gym Equipment",
                        "Cricket",
                        "Football",
                        "Yoga Mats",
                        "Cycling",
                        "Outdoor Sports"
                ),
                List.of(
                        "https://images.unsplash.com/photo-1517838277536-f5f99be501cd?w=600",
                        "https://images.unsplash.com/photo-1531415074868-036b1c57e329?w=600",
                        "https://images.unsplash.com/photo-1508098682722-e99c43a406b2?w=600",
                        "https://images.unsplash.com/photo-1544367567-0f2fcb009e0b?w=600",
                        "https://images.unsplash.com/photo-1485965120184-e220f721d03e?w=600"
                )
        ));

        // 7. Books & Education
        list.add(new CategorySpec(
                "Books & Education",
                List.of(
                        "Academic Books",
                        "Novels",
                        "Competitive Exam Books",
                        "Children's Books",
                        "Magazines"
                ),
                List.of(
                        "https://images.unsplash.com/photo-1512820790803-83ca734da794?w=600",
                        "https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?w=600",
                        "https://images.unsplash.com/photo-1497633762265-9d179a990aa6?w=600"
                )
        ));

        // 8. Toys & Games
        list.add(new CategorySpec(
                "Toys & Games",
                List.of(
                        "Educational Toys",
                        "Action Figures",
                        "Board Games",
                        "Remote Control Toys",
                        "Puzzles"
                ),
                List.of(
                        "https://images.unsplash.com/photo-1558060370-d644479cb6f7?w=600",
                        "https://images.unsplash.com/photo-1563245372-f21724e3856d?w=600",
                        "https://images.unsplash.com/photo-1610890716171-6b1bb98ffd09?w=600"
                )
        ));

        // 9. Automotive
        list.add(new CategorySpec(
                "Automotive",
                List.of(
                        "Car Accessories",
                        "Bike Accessories",
                        "Helmets",
                        "Car Electronics",
                        "Car Care Products"
                ),
                List.of(
                        "https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=600",
                        "https://images.unsplash.com/photo-1558981403-c5f9899a28bc?w=600",
                        "https://images.unsplash.com/photo-1558981806-ec527fa84c39?w=600"
                )
        ));

        // 10. Health & Wellness
        list.add(new CategorySpec(
                "Health & Wellness",
                List.of(
                        "Vitamins & Supplements",
                        "Medical Devices",
                        "Health Monitors",
                        "First Aid"
                ),
                List.of(
                        "https://images.unsplash.com/photo-1584308666744-24d5c474f2ae?w=600",
                        "https://images.unsplash.com/photo-1576091160399-112ba8d25d1d?w=600",
                        "https://images.unsplash.com/photo-1607613009820-a29f7bb81c04?w=600"
                )
        ));

        return list;
    }
}
