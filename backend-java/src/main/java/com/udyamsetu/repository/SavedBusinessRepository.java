package com.udyamsetu.repository;

import com.udyamsetu.entity.SavedBusinessEntity;
import com.udyamsetu.entity.SavedBusinessId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SavedBusinessRepository extends JpaRepository<SavedBusinessEntity, SavedBusinessId> {
    long countByIdUserId(UUID userId);

    @Query("""
            SELECT s FROM SavedBusinessEntity s
            JOIN FETCH s.businessIdea b
            JOIN FETCH b.category
            WHERE s.id.userId = :userId
            ORDER BY s.createdAt DESC, s.id.businessId ASC
            """)
    List<SavedBusinessEntity> findByUserIdOrdered(@Param("userId") UUID userId);
}
