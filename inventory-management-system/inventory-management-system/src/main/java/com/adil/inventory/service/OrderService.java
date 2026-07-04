package com.adil.inventory.service;

import com.adil.inventory.dto.OrderRequest;
import com.adil.inventory.entity.Order;
import com.adil.inventory.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderService {
    Order createOrder(OrderRequest request);
    Order getOrderByNumber(String orderNumber);
    Page<Order> getOrders(OrderStatus status, Pageable pageable);
    Order updateStatus(String orderNumber, OrderStatus status);
    void cancelOrder(String orderNumber);
}
