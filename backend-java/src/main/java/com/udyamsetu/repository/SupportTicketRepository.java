package com.udyamsetu.repository;

import com.udyamsetu.entity.SupportTicketEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SupportTicketRepository extends JpaRepository<SupportTicketEntity, Integer>, JpaSpecificationExecutor<SupportTicketEntity> {
    Optional<SupportTicketEntity> findByUserIdAndReferenceNumber(UUID userId, String referenceNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM SupportTicketEntity t WHERE t.referenceNumber = :referenceNumber")
    Optional<SupportTicketEntity> findByReferenceNumberForUpdate(@Param("referenceNumber") String referenceNumber);
}
