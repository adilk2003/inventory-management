package com.adil.inventory.service;

import com.adil.inventory.dto.ProductRequest;
import com.adil.inventory.entity.Product;
import com.adil.inventory.exception.DuplicateResourceException;
import com.adil.inventory.exception.InsufficientStockException;
import com.adil.inventory.exception.ResourceNotFoundException;
import com.adil.inventory.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private Product sampleProduct;
    private ProductRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .id(1L)
                .name("Wireless Mouse")
                .sku("SKU-001")
                .price(new BigDecimal("19.99"))
                .quantityInStock(50)
                .reorderThreshold(10)
                .build();

        sampleRequest = new ProductRequest();
        sampleRequest.setName("Wireless Mouse");
        sampleRequest.setSku("SKU-001");
        sampleRequest.setPrice(new BigDecimal("19.99"));
        sampleRequest.setQuantityInStock(50);
        sampleRequest.setReorderThreshold(10);
    }

    @Test
    void createProduct_savesAndReturnsProduct_whenSkuIsUnique() {
        when(productRepository.existsBySku("SKU-001")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

        Product result = productService.createProduct(sampleRequest);

        assertThat(result.getSku()).isEqualTo("SKU-001");
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void createProduct_throwsDuplicateResourceException_whenSkuAlreadyExists() {
        when(productRepository.existsBySku("SKU-001")).thenReturn(true);

        assertThatThrownBy(() -> productService.createProduct(sampleRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("SKU-001");

        verify(productRepository, never()).save(any());
    }

    @Test
    void getProductById_returnsProduct_whenFound() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        Product result = productService.getProductById(1L);

        assertThat(result.getName()).isEqualTo("Wireless Mouse");
    }

    @Test
    void getProductById_throwsResourceNotFoundException_whenMissing() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void decreaseStock_reducesQuantity_whenStockIsSufficient() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product result = productService.decreaseStock(1L, 20);

        assertThat(result.getQuantityInStock()).isEqualTo(30);
    }

    @Test
    void decreaseStock_throwsInsufficientStockException_whenNotEnoughStock() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        assertThatThrownBy(() -> productService.decreaseStock(1L, 999))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Insufficient stock");

        verify(productRepository, never()).save(any());
    }
}
