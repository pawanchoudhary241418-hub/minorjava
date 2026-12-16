package com.udyamsetu.repository;

import com.udyamsetu.entity.BusinessIdeaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface BusinessIdeaRepository extends JpaRepository<BusinessIdeaEntity, UUID>, JpaSpecificationExecutor<BusinessIdeaEntity> {
    Optional<BusinessIdeaEntity> findByIdAndActiveTrue(UUID id);
    Optional<BusinessIdeaEntity> findBySlug(String slug);
    List<BusinessIdeaEntity> findByActiveTrueOrderBySlugAsc();
    boolean existsByIdAndActiveTrue(UUID id);
}
