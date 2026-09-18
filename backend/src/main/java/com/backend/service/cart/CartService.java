package com.backend.service.cart;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.CartItemResponse;
import com.backend.dto.CartResponse;
import com.backend.entity.Cart;
import com.backend.entity.CartItem;
import com.backend.entity.Product;
import com.backend.entity.ProductImage;
import com.backend.entity.User;
import com.backend.repository.CartItemRepository;
import com.backend.repository.CartRepository;
import com.backend.repository.ProductImageRepository;
import com.backend.repository.ProductRepository;

@Service
public class CartService {
    private static final String DEFAULT_CURRENCY = "EUR";

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final SecureRandom secureRandom = new SecureRandom();
    private final long guestCartLifetimeSeconds;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductRepository productRepository,
            ProductImageRepository productImageRepository,
            @Value("${cart.guest-expiry-seconds:2592000}") long guestCartLifetimeSeconds) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
        this.guestCartLifetimeSeconds = guestCartLifetimeSeconds;
    }

    @Transactional(readOnly = true)
    public CartResponse view(User user, String rawGuestToken) {
        return findCart(user, rawGuestToken)
                .map(this::toResponse)
                .orElseGet(() -> CartResponse.empty(DEFAULT_CURRENCY));
    }

    @Transactional
    public CartMutationResult addItem(User user, String rawGuestToken, Long productId, Integer requestedQuantity) {
        int quantity = requestedQuantity == null ? 1 : requestedQuantity;
        if (quantity < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be at least 1.");
        }
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product not found."));
        if (product.getStockQuantity() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This product is out of stock.");
        }

        CartAndGuestToken resolved = getOrCreateCart(user, rawGuestToken);
        Cart cart = resolved.cart();

        CartItem item = cartItemRepository.findByCartIdAndProductId(cart.getId(), productId)
                .orElseGet(() -> {
                    CartItem newItem = new CartItem();
                    newItem.setCart(cart);
                    newItem.setProduct(product);
                    newItem.setQuantity(0);
                    return newItem;
                });
        int newQuantity = item.getQuantity() + quantity;
        if (newQuantity > product.getStockQuantity()) {
            int remaining = product.getStockQuantity() - item.getQuantity();
            if (remaining <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "You already have the maximum available quantity in your cart.");
            }
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only " + remaining + " more unit(s) available for this product.");
        }
        item.setQuantity(newQuantity);
        cartItemRepository.save(item);
        touchCart(cart);

        return new CartMutationResult(toResponse(cart), resolved.newGuestToken());
    }

    @Transactional
    public CartMutationResult updateItemQuantity(User user, String rawGuestToken, Long productId, Integer quantity) {
        if (quantity == null || quantity < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be at least 1.");
        }
        Cart cart = findCart(user, rawGuestToken)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart not found."));
        CartItem item = cartItemRepository.findByCartIdAndProductId(cart.getId(), productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart item not found."));
        if (quantity > item.getProduct().getStockQuantity()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only " + item.getProduct().getStockQuantity() + " unit(s) available for this product.");
        }
        item.setQuantity(quantity);
        cartItemRepository.save(item);
        touchCart(cart);

        return new CartMutationResult(toResponse(cart), null);
    }

    @Transactional
    public CartMutationResult removeItem(User user, String rawGuestToken, Long productId) {
        Cart cart = findCart(user, rawGuestToken)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart not found."));
        cartItemRepository.deleteByCartIdAndProductId(cart.getId(), productId);
        touchCart(cart);

        return new CartMutationResult(toResponse(cart), null);
    }

    @Transactional
    public void clear(User user, String rawGuestToken) {
        Cart cart = findCart(user, rawGuestToken).orElse(null);
        if (cart == null) {
            return;
        }
        clearCart(cart);
    }

    @Transactional
    public void clearUserCart(User user) {
        if (user == null) {
            return;
        }
        cartRepository.findByUserId(user.getId()).ifPresent(this::clearCart);
    }

    private Optional<Cart> findCart(User user, String rawGuestToken) {
        if (user != null) {
            return cartRepository.findByUserId(user.getId());
        }
        if (rawGuestToken == null || rawGuestToken.isBlank()) {
            return Optional.empty();
        }
        return cartRepository.findByGuestTokenHash(hash(rawGuestToken));
    }

    private CartAndGuestToken getOrCreateCart(User user, String rawGuestToken) {
        if (user != null) {
            Cart cart = cartRepository.findByUserId(user.getId()).orElseGet(() -> {
                Cart newCart = new Cart();
                newCart.setUser(user);
                newCart.setCurrency(DEFAULT_CURRENCY);
                return cartRepository.save(newCart);
            });
            return new CartAndGuestToken(cart, null);
        }

        if (rawGuestToken != null && !rawGuestToken.isBlank()) {
            Optional<Cart> existing = cartRepository.findByGuestTokenHash(hash(rawGuestToken));
            if (existing.isPresent()) {
                return new CartAndGuestToken(existing.get(), null);
            }
        }

        String newRawToken = generateRawToken();
        Cart cart = new Cart();
        cart.setGuestTokenHash(hash(newRawToken));
        cart.setCurrency(DEFAULT_CURRENCY);
        cart.setExpiresAt(LocalDateTime.now().plusSeconds(guestCartLifetimeSeconds));
        cart = cartRepository.save(cart);
        return new CartAndGuestToken(cart, newRawToken);
    }

    private void touchCart(Cart cart) {
        if (cart.getGuestTokenHash() != null) {
            cart.setExpiresAt(LocalDateTime.now().plusSeconds(guestCartLifetimeSeconds));
        }
        cartRepository.save(cart);
    }

    private void clearCart(Cart cart) {
        cartItemRepository.deleteByCartId(cart.getId());
        touchCart(cart);
    }

    private CartResponse toResponse(Cart cart) {
        List<CartItemResponse> items = cartItemRepository.findByCartIdOrderByCreatedAtAsc(cart.getId())
                .stream()
                .map(item -> CartItemResponse.from(item, findProductImageUrl(item.getProduct().getId())))
                .toList();
        return CartResponse.from(cart, items);
    }

    private String findProductImageUrl(Long productId) {
        return productImageRepository.findFirstByProductIdOrderByPrimaryImageDescSortOrderAsc(productId)
                .map(image -> image.getThumbnailUrl() == null ? image.getImageUrl() : image.getThumbnailUrl())
                .orElse(null);
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }

    private record CartAndGuestToken(Cart cart, String newGuestToken) {
    }

    public record CartMutationResult(CartResponse cart, String newGuestToken) {
    }
}
