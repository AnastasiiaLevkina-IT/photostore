
package com.photostore.photostore.repository;

import com.photostore.photostore.entity.Payment;
import com.photostore.photostore.enums.PaymentStatus;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;



public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByOrderId(Long orderId);

    Optional<Payment> findByIdAndOrderId(
            Long paymentId,
            Long orderId
    );

    List<Payment> findByPaymentStatus(PaymentStatus status);

    boolean existsByOrderIdAndPaymentStatus(
            Long orderId,
            PaymentStatus paymentStatus
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.id = :id")
    Optional<Payment> findByIdForUpdate(@Param("id") Long id);

    @Query("""
    SELECT p
    FROM Payment p
    JOIN FETCH p.order o
    WHERE o.user.id = :userId
    ORDER BY p.createdAt DESC
""")
    List<Payment> findAllByUserId(@Param("userId") Long userId);
}
