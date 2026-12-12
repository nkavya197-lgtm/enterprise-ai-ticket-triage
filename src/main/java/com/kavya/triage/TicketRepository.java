package com.kavya.triage;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public interface TicketRepository extends JpaRepository<TicketEntity, Long>, JpaSpecificationExecutor<TicketEntity> {

    /**
     * Filtered, paginated ticket search. Any null/blank filter is ignored.
     * Search text matches title, description, customer name, or module.
     *
     * <p>Built with the Criteria API so predicates are only added for filters
     * that are actually present. The previous JPQL version used
     * {@code (:param IS NULL OR ...)} guards; PostgreSQL cannot infer the
     * type of a null-bound parameter in that construct and rejects the
     * unfiltered query ("could not determine data type of parameter"),
     * while H2 accepts it — so the bug only appeared in production.
     */
    default Page<TicketEntity> search(String search, String category, String priority,
                                      String status, String source, Pageable pageable) {
        Specification<TicketEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + escapeLike(search.trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern, '\\'),
                        cb.like(cb.lower(root.get("description")), pattern, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.get("customerName"), "")), pattern, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.get("module"), "")), pattern, '\\')));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(root.get("triageCategory"), category));
            }
            if (priority != null && !priority.isBlank()) {
                predicates.add(cb.equal(root.get("triagePriority"), priority));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (source != null && !source.isBlank()) {
                predicates.add(cb.equal(root.get("triageSource"), source));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return findAll(spec, pageable);
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    @Query("SELECT t.status, COUNT(t) FROM TicketEntity t GROUP BY t.status")
    List<Object[]> countByStatus();

    @Query("SELECT t.triageCategory, COUNT(t) FROM TicketEntity t WHERE t.triageCategory IS NOT NULL GROUP BY t.triageCategory")
    List<Object[]> countByCategory();

    @Query("SELECT t.triagePriority, COUNT(t) FROM TicketEntity t WHERE t.triagePriority IS NOT NULL GROUP BY t.triagePriority")
    List<Object[]> countByPriority();

    @Query("SELECT t.triageSource, COUNT(t) FROM TicketEntity t WHERE t.triageSource IS NOT NULL GROUP BY t.triageSource")
    List<Object[]> countBySource();
}
