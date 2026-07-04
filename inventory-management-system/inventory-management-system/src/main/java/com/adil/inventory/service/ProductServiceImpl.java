package com.adil.inventory.service;

import com.adil.inventory.dto.ProductRequest;
import com.adil.inventory.entity.Product;
import com.adil.inventory.exception.DuplicateResourceException;
import com.adil.inventory.exception.InsufficientStockException;
import com.adil.inventory.exception.ResourceNotFoundException;
import com.adil.inventory.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Product catalog operations. Reads that don't change often (single lookups,
 * low-stock reports) are cached in Redis under the "products" cache; any
 * write invalidates the relevant cache entries so stale data is never served.
 */
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    @Override
    @Transactional
    public Product createProduct(ProductRequest request) {
        if (productRepository.existsBySku(request.getSku())) {
            throw new DuplicateResourceException("SKU already exists: " + request.getSku());
        }
        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .sku(request.getSku())
                .price(request.getPrice())
                .quantityInStock(request.getQuantityInStock())
                .reorderThreshold(request.getReorderThreshold())
                .build();
        return productRepository.save(product);
    }

    @Override
    @Cacheable(value = "products", key = "#id")
    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    @Override
    public Page<Product> searchProducts(String name, Pageable pageable) {
        if (name == null || name.isBlank()) {
            return productRepository.findAll(pageable);
        }
        return productRepository.findByNameContainingIgnoreCase(name, pageable);
    }

    @Override
    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public Product updateProduct(Long id, ProductRequest request) {
        Product product = getProductById(id);
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setQuantityInStock(request.getQuantityInStock());
        product.setReorderThreshold(request.getReorderThreshold());
        return productRepository.save(product);
    }

    @Override
    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public void deleteProduct(Long id) {
        Product product = getProductById(id);
        productRepository.delete(product);
    }

    @Override
    @Cacheable(value = "lowStockProducts")
    public List<Product> getLowStockProducts() {
        return productRepository.findLowStockProducts();
    }

    @Override
    @Transactional
    @CacheEvict(value = "products", key = "#productId")
    public Product decreaseStock(Long productId, int quantity) {
        Product product = getProductById(productId);
        if (product.getQuantityInStock() < quantity) {
            throw new InsufficientStockException(
                    "Insufficient stock for product '" + product.getName() + "'. Available: "
                            + product.getQuantityInStock() + ", requested: " + quantity);
        }
        product.setQuantityInStock(product.getQuantityInStock() - quantity);
        return productRepository.save(product);
    }
}
