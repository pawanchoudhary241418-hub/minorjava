package com.udyamsetu.service.feasibility;

import com.udyamsetu.entity.BusinessCategoryEntity;
import com.udyamsetu.entity.BusinessIdeaEntity;
import com.udyamsetu.repository.BusinessCategoryRepository;
import com.udyamsetu.repository.BusinessIdeaRepository;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class BusinessCatalogService {

    private final BusinessCategoryRepository categoryRepository;
    private final BusinessIdeaRepository ideaRepository;

    public BusinessCatalogService(
            BusinessCategoryRepository categoryRepository,
            BusinessIdeaRepository ideaRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.ideaRepository = ideaRepository;
    }

    public List<BusinessCategoryEntity> listCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc();
    }

    public Page<BusinessIdeaEntity> listBusinessIdeas(
            String categorySlug,
            BigDecimal minimumBudget,
            BigDecimal maximumBudget,
            String search,
            int limit,
            int offset
    ) {
        Specification<BusinessIdeaEntity> spec = (root, query, cb) -> {
            if (query != null && Long.class != query.getResultType() && long.class != query.getResultType()) {
                root.fetch("category", JoinType.INNER);
            }
            var categoryJoin = root.join("category", JoinType.INNER);
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("active")));

            if (categorySlug != null && !categorySlug.isBlank()) {
                predicates.add(cb.equal(categoryJoin.get("slug"), categorySlug));
            }
            if (minimumBudget != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("maximumInvestment"), minimumBudget));
            }
            if (maximumBudget != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("minimumInvestment"), maximumBudget));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        int pageNumber = offset / limit;
        Pageable pageable = PageRequest.of(pageNumber, limit, Sort.by("name").ascending().and(Sort.by("slug").ascending()));
        return ideaRepository.findAll(spec, pageable);
    }

    public Optional<BusinessIdeaEntity> getBusinessIdea(UUID id) {
        return ideaRepository.findByIdAndActiveTrue(id);
    }

    public List<BusinessIdeaEntity> allActiveBusinessIdeas() {
        return ideaRepository.findByActiveTrueOrderBySlugAsc();
    }
}
