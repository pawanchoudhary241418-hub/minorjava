package com.udyamsetu.repository;

import com.udyamsetu.entity.MarketEvidenceEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MarketEvidenceRepository extends JpaRepository<MarketEvidenceEntity, UUID>, JpaSpecificationExecutor<MarketEvidenceEntity> {
}
