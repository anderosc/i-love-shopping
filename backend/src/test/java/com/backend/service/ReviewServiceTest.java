package com.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.ReviewCreateRequest;
import com.backend.dto.ReviewResponse;
import com.backend.entity.OrderStatus;
import com.backend.entity.Product;
import com.backend.entity.Review;
import com.backend.entity.User;
import com.backend.repository.OrderItemRepository;
import com.backend.repository.ProductRepository;
import com.backend.repository.ReviewRepository;
import com.backend.repository.UserRepository;

class ReviewServiceTest {
    private ProductRepository productRepository;
    private ReviewRepository reviewRepository;
    private OrderItemRepository orderItemRepository;
    private UserRepository userRepository;
    private ReviewService reviewService;

    @BeforeEach
    void setUp() {
        productRepository = mock(ProductRepository.class);
        reviewRepository = mock(ReviewRepository.class);
        orderItemRepository = mock(OrderItemRepository.class);
        userRepository = mock(UserRepository.class);
        reviewService = new ReviewService(productRepository, reviewRepository, orderItemRepository, userRepository);
    }

    @Test
    void submitsReviewForPurchasedProductAndRecalculatesAverageRating() {
        User user = user(1L, "shopper@example.com");
        Product product = product(11L);
        Authentication authentication = authentication(user.getEmail());

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(productRepository.findById(11L)).thenReturn(Optional.of(product));
        when(orderItemRepository.hasPurchasedProduct(1L, 11L, List.of(
                OrderStatus.PAYMENT_SUCCESSFUL,
                OrderStatus.REFUND_PENDING,
                OrderStatus.REFUNDED))).thenReturn(true);
        when(reviewRepository.findByProductIdAndUserId(11L, 1L)).thenReturn(Optional.empty());
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reviewRepository.averageRatingByProductId(11L)).thenReturn(new BigDecimal("4.50"));
        when(reviewRepository.countByProductId(11L)).thenReturn(1L);

        ReviewResponse response = reviewService.submitReview(11L, authentication, new ReviewCreateRequest(5, "Great product."));

        assertEquals(5, response.rating());
        assertEquals("Great product.", response.body());
        assertEquals(new BigDecimal("4.50"), product.getRating());
        verify(productRepository).save(product);
    }

    @Test
    void rejectsReviewWhenProductWasNotPurchased() {
        User user = user(1L, "shopper@example.com");
        Product product = product(11L);

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(productRepository.findById(11L)).thenReturn(Optional.of(product));
        when(orderItemRepository.hasPurchasedProduct(anyLong(), anyLong(), any())).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reviewService.submitReview(11L, authentication(user.getEmail()), new ReviewCreateRequest(5, "Great product.")));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }

    @Test
    void listsReviewsByHelpfulVotesDescending() {
        User user = user(1L, "shopper@example.com");
        Product product = product(11L);
        Review first = review(product, user, 3, 1L, "Okay");
        Review second = review(product, user, 5, 7L, "Excellent");

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(productRepository.findById(11L)).thenReturn(Optional.of(product));
        when(orderItemRepository.hasPurchasedProduct(anyLong(), anyLong(), any())).thenReturn(true);
        when(reviewRepository.findByProductIdAndUserId(11L, 1L)).thenReturn(Optional.of(first));
        when(reviewRepository.findByProductIdOrderByHelpfulVotesDescCreatedAtDesc(11L)).thenReturn(List.of(second, first));
        when(reviewRepository.countByProductId(11L)).thenReturn(2L);
        when(reviewRepository.averageRatingByProductId(11L)).thenReturn(new BigDecimal("4.00"));

        var response = reviewService.getReviews(11L, authentication(user.getEmail()));

        assertEquals(List.of(7L, 1L), response.reviews().stream().map(ReviewResponse::helpfulVotes).map(Integer::longValue).toList());
        assertEquals(2L, response.reviewCount());
    }

    private Authentication authentication(String email) {
        return new UsernamePasswordAuthenticationToken(email, "ignored", List.of());
    }

    private User user(Long id, String email) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setFirstName("Jane");
        user.setLastName("Doe");
        return user;
    }

    private Product product(Long id) {
        Product product = new Product();
        product.setId(id);
        product.setRating(BigDecimal.ZERO);
        return product;
    }

    private Review review(Product product, User user, int rating, long helpfulVotes, String body) {
        Review review = new Review();
        review.setId(helpfulVotes);
        review.setProduct(product);
        review.setUser(user);
        review.setRating(rating);
        review.setBody(body);
        review.setHelpfulVotes((int) helpfulVotes);
        return review;
    }
}