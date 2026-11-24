package com.template.spring_service_template;

import com.template.spring_service_template.infrastructureShared.cache.annotations.PlatformCacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductQueryService {

    private final ProductRepository productRepository;

    public ProductQueryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @PlatformCacheable(cacheNames = "products")
    public List<Product> findAll() {
        return productRepository.findAll();
    }
}