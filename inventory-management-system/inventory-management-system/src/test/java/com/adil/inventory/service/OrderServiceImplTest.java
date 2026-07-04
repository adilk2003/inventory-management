package com.adil.inventory.service;

import com.adil.inventory.dto.OrderItemRequest;
import com.adil.inventory.dto.OrderRequest;
import com.adil.inventory.entity.Order;
import com.adil.inventory.entity.OrderStatus;
import com.adil.inventory.entity.Product;
import com.adil.inventory.exception.InsufficientStockException;
import com.adil.inventory.exception.ResourceNotFoundException;
import com.adil.inventory.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductService productService;

    @InjectMocks
    private OrderServiceImpl orderService;

    private Product product;
    private OrderRequest orderRequest;

    @BeforeEach
    void setUp() {
        product = Product.builder()
                .id(1L)
                .name("Wireless Mouse")
                .sku("SKU-001")
                .price(new BigDecimal("19.99"))
                .quantityInStock(30)
                .reorderThreshold(10)
                .build();

        OrderItemRequest itemRequest = new OrderItemRequest();
        itemRequest.setProductId(1L);
        itemRequest.setQuantity(2);

        orderRequest = new OrderRequest();
        orderRequest.setCustomerName("Jane Doe");
        orderRequest.setCustomerEmail("jane@example.com");
        orderRequest.setItems(List.of(itemRequest));
    }

    @Test
    void createOrder_calculatesTotalAndConfirmsOrder_whenStockIsSufficient() {
        when(productService.decreaseStock(eq(1L), eq(2))).thenReturn(product);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order result = orderService.createOrder(orderRequest);

        assertThat(result.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(result.getTotalAmount()).isEqualByComparingTo(new BigDecimal("39.98"));
        assertThat(result.getItems()).hasSize(1);
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void createOrder_propagatesInsufficientStockException_andDoesNotSaveOrder() {
        when(productService.decreaseStock(eq(1L), eq(2)))
                .thenThrow(new InsufficientStockException("Insufficient stock for product 'Wireless Mouse'"));

        assertThatThrownBy(() -> orderService.createOrder(orderRequest))
                .isInstanceOf(InsufficientStockException.class);

        verify(orderRepository, never()).save(any());
    }

    @Test
    void getOrderByNumber_returnsOrder_whenFound() {
        Order order = Order.builder().orderNumber("ORD-123").status(OrderStatus.CONFIRMED).build();
        when(orderRepository.findByOrderNumber("ORD-123")).thenReturn(Optional.of(order));

        Order result = orderService.getOrderByNumber("ORD-123");

        assertThat(result.getOrderNumber()).isEqualTo("ORD-123");
    }

    @Test
    void getOrderByNumber_throwsResourceNotFoundException_whenMissing() {
        when(orderRepository.findByOrderNumber("MISSING")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrderByNumber("MISSING"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void cancelOrder_setsStatusToCancelled() {
        Order order = Order.builder().orderNumber("ORD-123").status(OrderStatus.CONFIRMED).build();
        when(orderRepository.findByOrderNumber("ORD-123")).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        orderService.cancelOrder("ORD-123");

        verify(orderRepository).save(argThat(o -> o.getStatus() == OrderStatus.CANCELLED));
    }
}
