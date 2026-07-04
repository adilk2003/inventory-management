package com.adil.inventory.service;

import com.adil.inventory.dto.ProductRequest;
import com.adil.inventory.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ProductService {
    Product createProduct(ProductRequest request);
    Product getProductById(Long id);
    Page<Product> searchProducts(String name, Pageable pageable);
    Product updateProduct(Long id, ProductRequest request);
    void deleteProduct(Long id);
    List<Product> getLowStockProducts();
    Product decreaseStock(Long productId, int quantity);
}
