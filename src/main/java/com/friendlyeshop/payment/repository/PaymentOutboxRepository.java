package com.friendlyeshop.payment.repository;

import com.friendlyeshop.payment.model.PaymentOutbox;
import com.friendlyeshop.payment.model.enums.PaymentOutboxStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface PaymentOutboxRepository extends JpaRepository<PaymentOutbox, UUID> {

    @Query("SELECT o FROM PaymentOutbox o WHERE o.status = :status AND o.nextAttemptAt <= :now "
            + "ORDER BY o.occurredAt ASC, o.eventId ASC")
    List<PaymentOutbox> findReadyToPublish(
            @Param("status") PaymentOutboxStatus status,
            @Param("now") Instant now,
            Pageable pageable);

    long countByStatus(PaymentOutboxStatus status);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE PaymentOutbox o SET o.status = :status, o.publishedAt = :publishedAt "
            + "WHERE o.eventId = :eventId")
    int markPublished(
            @Param("eventId") UUID eventId,
            @Param("status") PaymentOutboxStatus status,
            @Param("publishedAt") Instant publishedAt);

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE PaymentOutbox o SET o.attempts = o.attempts + 1, o.nextAttemptAt = :nextAttemptAt "
            + "WHERE o.eventId = :eventId")
    int recordFailure(
            @Param("eventId") UUID eventId,
            @Param("nextAttemptAt") Instant nextAttemptAt);
}
