package com.backend.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import com.backend.dto.AdminOrderStatusUpdateRequest;
import com.backend.dto.AdminOrderSummaryResponse;
import com.backend.dto.AdminRefundRequest;
import com.backend.dto.AdminRefundResponse;
import com.backend.dto.AdminReviewResponse;
import com.backend.dto.AdminRoleAssignmentRequest;
import com.backend.dto.AdminUserResponse;
import com.backend.dto.DeliveryOptionRequest;
import com.backend.dto.DeliveryOptionResponse;
import com.backend.dto.ProductImportJobResponse;
import com.backend.dto.ProductRequest;
import com.backend.dto.ProductResponse;
import com.backend.service.AdminService;
import com.backend.service.ProductImportService;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("@adminAccessChecker.isAdminWithTwoFactor(authentication)")
public class AdminController {
    private final AdminService adminService;
    private final ProductImportService productImportService;

    public AdminController(AdminService adminService, ProductImportService productImportService) {
        this.adminService = adminService;
        this.productImportService = productImportService;
    }

    @GetMapping("/products")
    public List<ProductResponse> findProducts() {
        return adminService.findProducts();
    }

    @PostMapping("/products")
    public ProductResponse createProduct(@RequestBody ProductRequest request) {
        return adminService.createProduct(request);
    }

    @PutMapping("/products/{id}")
    public ProductResponse updateProduct(@PathVariable Long id, @RequestBody ProductRequest request) {
        return adminService.updateProduct(id, request);
    }

    @DeleteMapping("/products/{id}")
    public void deleteProduct(@PathVariable Long id) {
        adminService.deleteProduct(id);
    }

    @GetMapping("/delivery-options")
    public List<DeliveryOptionResponse> findDeliveryOptions() {
        return adminService.findDeliveryOptions();
    }

    @PostMapping("/delivery-options")
    public DeliveryOptionResponse createDeliveryOption(@RequestBody DeliveryOptionRequest request) {
        return adminService.createDeliveryOption(request);
    }

    @PutMapping("/delivery-options/{id}")
    public DeliveryOptionResponse updateDeliveryOption(@PathVariable UUID id, @RequestBody DeliveryOptionRequest request) {
        return adminService.updateDeliveryOption(id, request);
    }

    @DeleteMapping("/delivery-options/{id}")
    public void deleteDeliveryOption(@PathVariable UUID id) {
        adminService.deleteDeliveryOption(id);
    }

    @GetMapping("/orders")
    public List<AdminOrderSummaryResponse> findOrders() {
        return adminService.findOrders();
    }

    @PutMapping("/orders/{id}/status")
    public AdminOrderSummaryResponse updateOrderStatus(
            @PathVariable Long id,
            @RequestBody AdminOrderStatusUpdateRequest request,
            Authentication authentication) {
        return adminService.updateOrderStatus(id, request, authentication);
    }

    @GetMapping("/refunds")
    public List<AdminRefundResponse> findRefunds() {
        return adminService.findRefunds();
    }

    @PostMapping("/orders/{id}/refunds")
    public AdminRefundResponse createRefund(
            @PathVariable Long id,
            @RequestBody AdminRefundRequest request,
            Authentication authentication) {
        return adminService.createRefund(id, request, authentication);
    }

    @GetMapping("/users")
    public List<AdminUserResponse> findUsers() {
        return adminService.findUsers();
    }

    @GetMapping("/roles")
    public List<String> findRoles() {
        return adminService.findAvailableRoles();
    }

    @PutMapping("/users/{id}/roles")
    public AdminUserResponse updateUserRoles(@PathVariable Long id, @RequestBody AdminRoleAssignmentRequest request) {
        return adminService.updateUserRoles(id, request);
    }

    @GetMapping("/reviews")
    public List<AdminReviewResponse> findReviews() {
        return adminService.findReviews();
    }

    @PutMapping("/reviews/{id}/approve")
    public void approveReview(@PathVariable Long id) {
        adminService.approveReview(id);
    }

    @DeleteMapping("/reviews/{id}")
    public void deleteReview(@PathVariable Long id) {
        adminService.deleteReview(id);
    }

    @PostMapping(path = "/products/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductImportJobResponse importProducts(
            Authentication authentication,
            @RequestParam("file") MultipartFile file) {
        return productImportService.importProducts(file, adminService.resolveAuthenticatedUser(authentication));
    }

    @GetMapping("/product-import-jobs")
    public List<ProductImportJobResponse> findImportJobs() {
        return productImportService.findJobs();
    }
}