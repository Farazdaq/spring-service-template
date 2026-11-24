package com.template.spring_service_template;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductQueryService productQueryService;

    public ProductController(ProductQueryService productQueryService) {
        this.productQueryService = productQueryService;
    }

    /**
     * GET /api/products
     *
     * Returns all products from the database.
     */
    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts() {

        List<Product> products = productQueryService.findAll();

        return ResponseEntity.ok(products);
    }
}