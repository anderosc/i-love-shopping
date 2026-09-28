package com.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.AdminReviewResponse;
import com.backend.dto.ProductReviewsResponse;
import com.backend.dto.ReviewCreateRequest;
import com.backend.dto.ReviewResponse;
import com.backend.entity.OrderStatus;
import com.backend.entity.Product;
import com.backend.entity.Review;
import com.backend.entity.ReviewHelpfulVote;
import com.backend.entity.User;
import com.backend.repository.OrderItemRepository;
import com.backend.repository.ProductRepository;
import com.backend.repository.ReviewRepository;
import com.backend.repository.ReviewHelpfulVoteRepository;
import com.backend.repository.UserRepository;

@Service
public class ReviewService {
    private static final List<OrderStatus> PURCHASED_STATUSES = List.of(
            OrderStatus.PAYMENT_SUCCESSFUL,
            OrderStatus.SHIPPED,
            OrderStatus.DELIVERED,
            OrderStatus.REFUND_PENDING,
            OrderStatus.REFUNDED);

    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;
    private final ReviewHelpfulVoteRepository reviewHelpfulVoteRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;

    public ReviewService(
            ProductRepository productRepository,
            ReviewRepository reviewRepository,
            ReviewHelpfulVoteRepository reviewHelpfulVoteRepository,
            OrderItemRepository orderItemRepository,
            UserRepository userRepository) {
        this.productRepository = productRepository;
        this.reviewRepository = reviewRepository;
        this.reviewHelpfulVoteRepository = reviewHelpfulVoteRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ProductReviewsResponse getReviews(Long productId, Authentication authentication) {
        Product product = getProduct(productId);
        User user = resolveUser(authentication);
        boolean canReview = user != null
                && orderItemRepository.hasPurchasedProduct(user.getId(), productId, PURCHASED_STATUSES)
                && reviewRepository.findByProductIdAndUserId(productId, user.getId()).isEmpty();

        List<Review> approvedReviews = reviewRepository.findByProductIdAndApprovedTrueOrderByHelpfulVotesDescCreatedAtDesc(productId);
        Set<Long> helpfulReviewIds = user == null || approvedReviews.isEmpty()
            ? Set.of()
            : reviewHelpfulVoteRepository.findReviewIdsByUserIdAndReviewIdIn(
                user.getId(), approvedReviews.stream().map(Review::getId).toList());
        List<ReviewResponse> reviews = approvedReviews.stream()
            .map(review -> ReviewResponse.from(review, helpfulReviewIds.contains(review.getId())))
                .toList();

        return new ProductReviewsResponse(
                product.getId(),
                product.getRating(),
                reviewRepository.countByProductIdAndApprovedTrue(productId),
                canReview,
                reviews);
    }

    @Transactional
    public ReviewResponse submitReview(Long productId, Authentication authentication, ReviewCreateRequest request) {
        User user = resolveRequiredUser(authentication);
        Product product = getProduct(productId);
        validateReviewRequest(request);

        if (!orderItemRepository.hasPurchasedProduct(user.getId(), productId, PURCHASED_STATUSES)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only review products you have purchased.");
        }
        if (reviewRepository.findByProductIdAndUserId(productId, user.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already reviewed this product.");
        }

        Review review = new Review();
        review.setProduct(product);
        review.setUser(user);
        review.setRating(request.rating());
        review.setBody(request.body().trim());
        review.setReviewerName(normalizeReviewerName(request.reviewerName()));
        reviewRepository.save(review);

        recalculateProductRating(product);
        return ReviewResponse.from(review);
    }

    @Transactional
    public ReviewResponse markHelpful(Long productId, Long reviewId, Authentication authentication) {
        User user = resolveRequiredUser(authentication);
        Review review = reviewRepository.findByIdAndProductId(reviewId, productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found."));

        if (reviewHelpfulVoteRepository.existsByReviewIdAndUserId(reviewId, user.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already marked this review as helpful.");
        }

        ReviewHelpfulVote vote = new ReviewHelpfulVote();
        vote.setReview(review);
        vote.setUser(user);
        reviewHelpfulVoteRepository.save(vote);
        review.setHelpfulVotes(review.getHelpfulVotes() + 1);
        reviewRepository.save(review);
        return ReviewResponse.from(review, true);
    }

    @Transactional(readOnly = true)
    public List<AdminReviewResponse> findAllForAdmin() {
        return reviewRepository.findByApprovedFalseOrderByCreatedAtDesc().stream()
                .map(AdminReviewResponse::from)
                .toList();
    }

    @Transactional
    public void approveForAdmin(Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found."));
        review.setApproved(true);
        reviewRepository.save(review);
        recalculateProductRating(review.getProduct());
    }

    @Transactional
    public void deleteForAdmin(Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found."));
        Product product = review.getProduct();
        reviewRepository.delete(review);
        recalculateProductRating(product);
    }

    private void recalculateProductRating(Product product) {
        BigDecimal average = reviewRepository.averageRatingByProductIdAndApprovedTrue(product.getId());
        product.setRating(average == null ? BigDecimal.ZERO : average.setScale(2, RoundingMode.HALF_UP));
        productRepository.save(product);
    }

    private Product getProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
    }

    private void validateReviewRequest(ReviewCreateRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Review details are required.");
        }
        if (request.rating() == null || request.rating() < 1 || request.rating() > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating must be between 1 and 5.");
        }
        if (request.body() == null || request.body().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Review text is required.");
        }
        if (request.body().trim().length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Review text must be 2000 characters or fewer.");
        }
        if (request.reviewerName() != null && request.reviewerName().trim().length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reviewer name must be 120 characters or fewer.");
        }
    }

    private String normalizeReviewerName(String reviewerName) {
        if (reviewerName == null) {
            return null;
        }

        String normalized = reviewerName.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    private User resolveRequiredUser(Authentication authentication) {
        User user = resolveUser(authentication);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login is required.");
        }
        return user;
    }

    private User resolveUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof OidcUser oidcUser) {
            return userRepository
                    .findByProviderAndProviderSubject("google", oidcUser.getSubject())
                    .or(() -> userRepository.findByEmail(oidcUser.getEmail()))
                    .orElse(null);
        }

        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }
}