package com.kavya.triage;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TicketRepository extends JpaRepository<TicketEntity, Long> {

    /**
     * Filtered, paginated ticket search. Any null/blank filter is ignored.
     * Search text matches title, description, customer name, or module.
     */
    @Query("""
            SELECT t FROM TicketEntity t WHERE
              (:search IS NULL OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%'))
                                OR LOWER(t.description) LIKE LOWER(CONCAT('%', :search, '%'))
                                OR LOWER(COALESCE(t.customerName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                                OR LOWER(COALESCE(t.module, '')) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:category IS NULL OR t.triageCategory = :category)
              AND (:priority IS NULL OR t.triagePriority = :priority)
              AND (:status IS NULL OR t.status = :status)
              AND (:source IS NULL OR t.triageSource = :source)
            """)
    Page<TicketEntity> search(@Param("search") String search,
                              @Param("category") String category,
                              @Param("priority") String priority,
                              @Param("status") String status,
                              @Param("source") String source,
                              Pageable pageable);

    @Query("SELECT t.status, COUNT(t) FROM TicketEntity t GROUP BY t.status")
    List<Object[]> countByStatus();

    @Query("SELECT t.triageCategory, COUNT(t) FROM TicketEntity t WHERE t.triageCategory IS NOT NULL GROUP BY t.triageCategory")
    List<Object[]> countByCategory();

    @Query("SELECT t.triagePriority, COUNT(t) FROM TicketEntity t WHERE t.triagePriority IS NOT NULL GROUP BY t.triagePriority")
    List<Object[]> countByPriority();

    @Query("SELECT t.triageSource, COUNT(t) FROM TicketEntity t WHERE t.triageSource IS NOT NULL GROUP BY t.triageSource")
    List<Object[]> countBySource();
}
