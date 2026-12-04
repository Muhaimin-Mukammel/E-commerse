package com.ecomerse.usermode.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderItemTest {

    @Mock
    private Order order;

    @Test
    @DisplayName("Should return unitPrice multiplied by quantity")
    void getLineTotal_ShouldReturnUnitPriceMultipliedByQuantity() {
        OrderItem orderItem = new OrderItem(order, UUID.randomUUID(), "Cow", BigDecimal.valueOf(55000), 2);

        BigDecimal ans = orderItem.getLineTotal();

        assertEquals(new BigDecimal("110000"), ans);
    }

    @Test
    @DisplayName("Should return zero because unitPrice is null")
    void getLineTotal_WhenUnitPriceIsNull_ShouldReturnZero() {
        OrderItem orderItem = new OrderItem(order, UUID.randomUUID(), "Cow", null, 2);
        BigDecimal ans = orderItem.getLineTotal();
        assertEquals(BigDecimal.ZERO, ans);
    }

    @Test
    @DisplayName("Should return zero because quantity is null")
    void getLineTotal_WhenQuantityIsNull_ShouldReturnZero() {
        OrderItem orderItem = new OrderItem(order, UUID.randomUUID(), "Cow", new BigDecimal("10000"), null);
        BigDecimal ans = orderItem.getLineTotal();
        assertEquals(BigDecimal.ZERO, ans);
    }
}