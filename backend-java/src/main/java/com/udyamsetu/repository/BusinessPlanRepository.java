package com.udyamsetu.repository;

import com.udyamsetu.entity.BusinessPlanEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BusinessPlanRepository extends JpaRepository<BusinessPlanEntity, UUID> {
    long countByUserId(UUID userId);
    Page<BusinessPlanEntity> findByUserIdOrderByUpdatedAtDescIdAsc(UUID userId, Pageable pageable);
    Optional<BusinessPlanEntity> findByIdAndUserId(UUID id, UUID userId);
    List<BusinessPlanEntity> findTop8ByUserIdOrderByCreatedAtDescIdDesc(UUID userId);

    @Query("""
            SELECT p FROM BusinessPlanEntity p
            WHERE p.userId = :userId AND p.updatedAt > p.createdAt
            ORDER BY p.updatedAt DESC, p.id DESC
            """)
    List<BusinessPlanEntity> findRecentlyUpdatedByUserId(@Param("userId") UUID userId, Pageable pageable);
}
