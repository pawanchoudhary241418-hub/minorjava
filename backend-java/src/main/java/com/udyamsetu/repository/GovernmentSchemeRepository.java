package com.udyamsetu.repository;

import com.udyamsetu.entity.GovernmentSchemeEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GovernmentSchemeRepository extends JpaRepository<GovernmentSchemeEntity, UUID> {
    List<GovernmentSchemeEntity> findByActiveTrueOrderByNameAsc();
    Optional<GovernmentSchemeEntity> findByIdAndActiveTrue(UUID id);
    Optional<GovernmentSchemeEntity> findBySlugAndActiveTrue(String slug);
    Optional<GovernmentSchemeEntity> findBySlug(String slug);
}
