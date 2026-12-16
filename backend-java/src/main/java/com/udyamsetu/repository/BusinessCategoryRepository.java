package com.udyamsetu.repository;

import com.udyamsetu.entity.BusinessCategoryEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BusinessCategoryRepository extends JpaRepository<BusinessCategoryEntity, UUID> {
    List<BusinessCategoryEntity> findByActiveTrueOrderByNameAsc();
    Optional<BusinessCategoryEntity> findBySlug(String slug);
}
