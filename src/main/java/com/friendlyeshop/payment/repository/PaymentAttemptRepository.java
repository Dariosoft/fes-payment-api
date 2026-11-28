package com.friendlyeshop.payment.repository;

import com.friendlyeshop.payment.model.PaymentAttempt;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, UUID> {

    Optional<PaymentAttempt> findByIdempotencyKey(String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select attempt from PaymentAttempt attempt where attempt.id = :id")
    Optional<PaymentAttempt> findByIdForUpdate(@Param("id") UUID id);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "INSERT INTO payment_attempts "
            + "(id, order_id, tenant_id, provider, status, idempotency_key, amount, currency, "
            + "created_at, updated_at) "
            + "VALUES (:id, :orderId, :tenantId, :provider, :status, :idempotencyKey, :amount, "
            + ":currency, :createdAt, :updatedAt) "
            + "ON CONFLICT (idempotency_key) DO NOTHING", nativeQuery = true)
    int insertIfAbsent(
            @Param("id") UUID id,
            @Param("orderId") UUID orderId,
            @Param("tenantId") UUID tenantId,
            @Param("provider") String provider,
            @Param("status") String status,
            @Param("idempotencyKey") String idempotencyKey,
            @Param("amount") BigDecimal amount,
            @Param("currency") String currency,
            @Param("createdAt") Instant createdAt,
            @Param("updatedAt") Instant updatedAt);
}
