package com.backend.repository;

import java.util.List;

import com.backend.entity.OrderStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.backend.entity.OrderItem;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrderIdOrderByIdAsc(Long orderId);

        @Query("""
                        select count(oi) > 0
                        from OrderItem oi
                        where oi.order.user.id = :userId
                            and oi.product.id = :productId
                            and oi.order.status in :statuses
                        """)
        boolean hasPurchasedProduct(
                        @Param("userId") Long userId,
                        @Param("productId") Long productId,
                        @Param("statuses") List<OrderStatus> statuses);
}
