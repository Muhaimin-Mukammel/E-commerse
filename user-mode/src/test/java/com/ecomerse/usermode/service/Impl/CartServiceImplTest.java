package com.ecomerse.usermode.service.Impl;

import com.ecomerse.usermode.entity.Cart;
import com.ecomerse.usermode.entity.Product;
import com.ecomerse.usermode.entity.UserAccount;
import com.ecomerse.usermode.repository.AccountRepository;
import com.ecomerse.usermode.repository.CartRepository;
import com.ecomerse.usermode.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.UUID;

class CartServiceImplTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CartServiceImpl cartService;

    private UUID clientId;
    private UUID userId;
    private UUID productId;

    private UserAccount userAccount;
    private Cart cart;
    private Product product;;

    @BeforeEach
    void setUp() {
        clientId = UUID.randomUUID();
        userId = UUID.randomUUID();
        productId = UUID.randomUUID();

        userAccount = new UserAccount(clientId, "Test User", "test@example.com", "01700000000");
        userAccount.setUserId(userId);

        cart = new Cart();
        cart.setCartId(100L);
        cart.setCartItems(new ArrayList<>());
        cart.setTotalValue(BigDecimal.ZERO);

        product = new Product();
        product.setProductId(productId);
        product.setProductName("Test Product");
        product.setProductPrice(new BigDecimal("100.00"));
    }

    @Test
    void addItemToCart() {
    }

    @Test
    void removeItemFromCart() {
    }

    @Test
    void clearCart() {
    }
}