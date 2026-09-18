package com.backend.service.cart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.backend.entity.Cart;
import com.backend.entity.CartItem;
import com.backend.entity.Product;
import com.backend.repository.CartItemRepository;
import com.backend.repository.CartRepository;
import com.backend.repository.ProductImageRepository;
import com.backend.repository.ProductRepository;

class CartServiceTest {
    private CartRepository cartRepository;
    private CartItemRepository cartItemRepository;
    private ProductRepository productRepository;
    private ProductImageRepository productImageRepository;
    private CartService cartService;

    @BeforeEach
    void setUp() {
        cartRepository = mock(CartRepository.class);
        cartItemRepository = mock(CartItemRepository.class);
        productRepository = mock(ProductRepository.class);
        productImageRepository = mock(ProductImageRepository.class);
        cartService = new CartService(cartRepository, cartItemRepository, productRepository, productImageRepository, 3600);
    }

    @Test
    void preservesGuestCartAcrossRequests() {
        Product product = product(1L, "Coffee Mug", "coffee-mug", new BigDecimal("12.50"), 5);
        AtomicReference<Cart> storedCart = new AtomicReference<>();
        AtomicReference<CartItem> storedItem = new AtomicReference<>();

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(cartRepository.findByGuestTokenHash(anyString())).thenAnswer(invocation -> Optional.ofNullable(storedCart.get()));
        when(cartRepository.save(any(Cart.class))).thenAnswer(invocation -> {
            Cart cart = invocation.getArgument(0);
            cart.setId(10L);
            storedCart.set(cart);
            return cart;
        });
        when(cartItemRepository.findByCartIdAndProductId(10L, 1L)).thenAnswer(invocation -> Optional.ofNullable(storedItem.get()));
        when(cartItemRepository.save(any(CartItem.class))).thenAnswer(invocation -> {
            CartItem item = invocation.getArgument(0);
            item.setId(20L);
            storedItem.set(item);
            return item;
        });
        when(cartItemRepository.findByCartIdOrderByCreatedAtAsc(10L)).thenAnswer(invocation -> storedItem.get() == null ? java.util.List.of() : java.util.List.of(storedItem.get()));

        CartService.CartMutationResult firstResult = cartService.addItem(null, null, 1L, 1);
        assertNotNull(firstResult.newGuestToken());
        assertEquals(1, firstResult.cart().items().size());
        assertEquals(1, firstResult.cart().items().get(0).quantity());
        assertEquals(new BigDecimal("12.50"), firstResult.cart().subtotal());

        CartService.CartMutationResult secondResult = cartService.addItem(null, firstResult.newGuestToken(), 1L, 1);
        assertEquals(null, secondResult.newGuestToken());
        assertEquals(1, secondResult.cart().items().size());
        assertEquals(2, secondResult.cart().items().get(0).quantity());
        assertEquals(new BigDecimal("25.00"), secondResult.cart().subtotal());
    }

    @Test
    void rejectsQuantityAboveAvailableStock() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product(1L, "Notebook", "notebook", new BigDecimal("4.99"), 2)));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.addItem(null, null, 1L, 3));

        assertEquals(409, exception.getStatusCode().value());
    }

    private Product product(Long id, String name, String slug, BigDecimal price, int stockQuantity) {
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setSlug(slug);
        product.setPrice(price);
        product.setStockQuantity(stockQuantity);
        return product;
    }
}
