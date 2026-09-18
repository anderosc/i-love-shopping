package com.backend.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.AdminOrderStatusUpdateRequest;
import com.backend.dto.AdminOrderSummaryResponse;
import com.backend.dto.AdminReviewResponse;
import com.backend.dto.AdminRoleAssignmentRequest;
import com.backend.dto.AdminUserResponse;
import com.backend.dto.DeliveryOptionRequest;
import com.backend.dto.DeliveryOptionResponse;
import com.backend.dto.ProductResponse;
import com.backend.dto.ProductRequest;
import com.backend.entity.DeliveryOption;
import com.backend.entity.Order;
import com.backend.entity.OrderStatus;
import com.backend.entity.OrderStatusHistory;
import com.backend.entity.User;
import com.backend.entity.UserRole;
import com.backend.repository.DeliveryOptionRepository;
import com.backend.repository.OrderRepository;
import com.backend.repository.OrderStatusHistoryRepository;
import com.backend.repository.RoleRepository;
import com.backend.repository.UserRepository;
import com.backend.service.ReviewService;
import com.backend.service.ProductService;

@Service
public class AdminService {
    private final DeliveryOptionRepository deliveryOptionRepository;
    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ProductService productService;
    private final ReviewService reviewService;

    public AdminService(
            DeliveryOptionRepository deliveryOptionRepository,
            OrderRepository orderRepository,
            OrderStatusHistoryRepository orderStatusHistoryRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            ProductService productService,
            ReviewService reviewService) {
        this.deliveryOptionRepository = deliveryOptionRepository;
        this.orderRepository = orderRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.productService = productService;
        this.reviewService = reviewService;
    }

    @Transactional(readOnly = true)
    public List<DeliveryOptionResponse> findDeliveryOptions() {
        return deliveryOptionRepository.findAllByOrderByActiveDescNameAsc().stream()
                .map(DeliveryOptionResponse::from)
                .toList();
    }

    @Transactional
    public DeliveryOptionResponse createDeliveryOption(DeliveryOptionRequest request) {
        DeliveryOption option = new DeliveryOption();
        applyDeliveryOption(option, request);
        return DeliveryOptionResponse.from(deliveryOptionRepository.save(option));
    }

    @Transactional
    public DeliveryOptionResponse updateDeliveryOption(UUID id, DeliveryOptionRequest request) {
        DeliveryOption option = deliveryOptionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery option not found."));
        applyDeliveryOption(option, request);
        return DeliveryOptionResponse.from(deliveryOptionRepository.save(option));
    }

    @Transactional
    public void deleteDeliveryOption(UUID id) {
        if (!deliveryOptionRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery option not found.");
        }
        deliveryOptionRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<AdminOrderSummaryResponse> findOrders() {
        return orderRepository.findAll().stream()
                .sorted(java.util.Comparator.comparing(Order::getCreatedAt).reversed().thenComparing(Order::getId).reversed())
                .map(AdminOrderSummaryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findProducts() {
        return productService.findAll();
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        return productService.create(request);
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        return productService.update(id, request);
    }

    @Transactional
    public void deleteProduct(Long id) {
        productService.delete(id);
    }

    @Transactional
    public AdminOrderSummaryResponse updateOrderStatus(Long orderId, AdminOrderStatusUpdateRequest request, Authentication authentication) {
        if (request == null || request.status() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order status is required.");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        OrderStatus previousStatus = order.getStatus();
        OrderStatus newStatus = request.status();

        order.setStatus(newStatus);
        if (newStatus == OrderStatus.PAYMENT_SUCCESSFUL && order.getPlacedAt() == null) {
            order.setPlacedAt(LocalDateTime.now());
        }
        if (newStatus == OrderStatus.CANCELED) {
            order.setCancelledAt(LocalDateTime.now());
        }

        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(order);
        history.setOldStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setChangedBy(findAuthenticatedUser(authentication));
        history.setNote(request.note());

        orderStatusHistoryRepository.save(history);
        orderRepository.save(order);
        return AdminOrderSummaryResponse.from(order);
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> findUsers() {
        return userRepository.findAll().stream()
                .sorted(java.util.Comparator.comparing(User::getCreatedAt, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())).reversed()
                        .thenComparing(User::getId, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())).reversed())
                .map(AdminUserResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> findAvailableRoles() {
        return roleRepository.findAll().stream()
                .map(UserRole::getName)
                .sorted()
                .toList();
    }

    @Transactional
    public AdminUserResponse updateUserRoles(Long userId, AdminRoleAssignmentRequest request) {
        if (request == null || request.roles() == null || request.roles().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one role must be assigned.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));

        List<UserRole> roles = request.roles().stream()
                .distinct()
                .map(roleName -> roleRepository.findByName(roleName)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown role: " + roleName)))
                .toList();

        user.getRoles().clear();
        user.getRoles().addAll(roles);
        user.setUpdatedAt(LocalDateTime.now());
        return AdminUserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<AdminReviewResponse> findReviews() {
        return reviewService.findAllForAdmin();
    }

    @Transactional
    public void deleteReview(Long reviewId) {
        reviewService.deleteForAdmin(reviewId);
    }

    private void applyDeliveryOption(DeliveryOption option, DeliveryOptionRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Delivery option details are required.");
        }
        if (request.name() == null || request.name().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Delivery option name is required.");
        }
        if (request.price() == null || request.price().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Delivery option price must be zero or greater.");
        }
        if (request.estimatedDaysMin() == null || request.estimatedDaysMin() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum delivery days must be zero or greater.");
        }
        if (request.estimatedDaysMax() == null || request.estimatedDaysMax() < request.estimatedDaysMin()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Maximum delivery days must be greater than or equal to the minimum.");
        }

        option.setName(request.name().trim());
        option.setDescription(request.description() == null ? null : request.description().trim());
        option.setPrice(request.price());
        option.setEstimatedDaysMin(request.estimatedDaysMin());
        option.setEstimatedDaysMax(request.estimatedDaysMax());
        option.setActive(request.active() == null || request.active());
    }

    private User findAuthenticatedUser(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        if (authentication.getPrincipal() instanceof OidcUser oidcUser) {
            return userRepository
                    .findByProviderAndProviderSubject("google", oidcUser.getSubject())
                    .or(() -> userRepository.findByEmail(oidcUser.getEmail()))
                    .orElse(null);
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }

    public User resolveAuthenticatedUser(Authentication authentication) {
        return findAuthenticatedUser(authentication);
    }
}