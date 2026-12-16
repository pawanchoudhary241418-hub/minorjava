package com.udyamsetu.service.feasibility;

import com.udyamsetu.entity.MarketEvidenceEntity;
import com.udyamsetu.repository.MarketEvidenceRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class MarketEvidenceService {

    private final MarketEvidenceRepository repository;

    public MarketEvidenceService(MarketEvidenceRepository repository) {
        this.repository = repository;
    }

    public List<MarketEvidenceEntity> listMarketEvidence(
            String state,
            String district,
            String village,
            String categorySlug,
            int limit
    ) {
        if (state == null || state.isBlank()) {
            return List.of();
        }
        Specification<MarketEvidenceEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(cb.lower(root.get("state")), state.trim().toLowerCase(Locale.ROOT)));
            if (district != null && !district.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("district")), district.trim().toLowerCase(Locale.ROOT)));
            }
            if (village != null && !village.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("village")), village.trim().toLowerCase(Locale.ROOT)));
            }
            if (categorySlug != null && !categorySlug.isBlank()) {
                predicates.add(cb.or(
                        cb.equal(root.get("categorySlug"), categorySlug),
                        cb.isNull(root.get("categorySlug"))
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return repository.findAll(spec, PageRequest.of(0, limit, Sort.by("collectedAt").descending())).getContent();
    }
}
