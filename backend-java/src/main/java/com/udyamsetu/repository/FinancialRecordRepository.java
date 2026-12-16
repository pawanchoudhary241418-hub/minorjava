package com.udyamsetu.repository;

import com.udyamsetu.entity.FinancialRecordEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FinancialRecordRepository extends JpaRepository<FinancialRecordEntity, UUID> {
    long countByUserId(UUID userId);
    Page<FinancialRecordEntity> findByUserIdOrderByCreatedAtDescIdDesc(UUID userId, Pageable pageable);
    Optional<FinancialRecordEntity> findByIdAndUserId(UUID id, UUID userId);
}
