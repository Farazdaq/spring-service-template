package com.template.spring_service_template;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // ==========================================
    // STANDARD CRUD OPERATIONS
    // ==========================================

    // Get all products
    @Override
    List<Product> findAll();

    // Get product by database ID
    @Override
    Optional<Product> findById(Long id);

    // Insert or update a product
    @Override
    <S extends Product> S save(S product);

    // Delete product by database ID
    @Override
    void deleteById(Long id);

    // Count all products
    @Override
    long count();

    // Check whether product exists
    @Override
    boolean existsById(Long id);


    // ==========================================
    // CUSTOM PRODUCT QUERIES
    // ==========================================

    // Find products by business product ID
    Optional<Product> findByProductId(String productId);

    // Find product by SKU
    Optional<Product> findBySku(String sku);

    // Find products by name
    List<Product> findByNameContainingIgnoreCase(String name);

    // Find products by status
    List<Product> findByStatus(String status);

    // Find products by status and name
    List<Product> findByStatusAndNameContainingIgnoreCase(
            String status,
            String name
    );

    // Find products with price less than or equal to a value
    List<Product> findByPriceLessThanEqual(java.math.BigDecimal price);

    // Find products with available stock
    List<Product> findByStockQuantityGreaterThan(Integer quantity);
}
