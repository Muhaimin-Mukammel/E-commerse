package com.ecomerse.usermode.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderTest {

    @Mock
    private OrderItem item1;

    @Mock
    private OrderItem item2;

    @Test
    @DisplayName("should sum all OrderItem line totals")
    void recalculateValue_shouldSumAllLineTotals() {
        Order order = new Order(100L, UUID.randomUUID());

        when(item1.getLineTotal()).thenReturn(BigDecimal.valueOf(56.6));
        when(item2.getLineTotal()).thenReturn(BigDecimal.valueOf(56.7));

        order.addItem(item1);
        order.addItem(item2);

        order.recalculateValue();

        assertEquals(new BigDecimal("113.3"), order.getValue());
        verify(item1).getLineTotal();
        verify(item2).getLineTotal();
    }

    @Test
    @DisplayName("")
    void recalculateValue_whenNoItems_shouldBeZero(){
        Order order = new Order(100L, UUID.randomUUID());

        order.recalculateValue();

        assertEquals(BigDecimal.ZERO, order.getValue());
    }

    @Test
    @DisplayName("should add the item to the list and set the order reference on the item")
    void addItem_shouldAddItemAndSetBackReference() {
        Order order = new Order(100L, UUID.randomUUID());
        OrderItem item = new OrderItem();

        order.addItem(item);

        assertEquals(1, order.getOrderItems().size());
        assertSame(item, order.getOrderItems().get(0));
        assertSame(order, item.getOrder());
    }
}