package com.campus.lostandfound.repository;
import com.campus.lostandfound.model.Item;
import com.campus.lostandfound.model.ItemStatus;
import com.campus.lostandfound.model.ReportType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ItemRepository extends JpaRepository<Item, Long> {
    List<Item> findByReporterId(Long reporterId);
    List<Item> findByReportType(ReportType reportType);
    List<Item> findAllByOrderByIdDesc();

    List<Item> findByReporterIdAndReportTypeOrderByIdDesc(Long reporterId, ReportType reportType);
    List<Item> findByStatusOrderByIdDesc(ItemStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Item i where i.id = :id")
    java.util.Optional<Item> findByIdForUpdate(@Param("id") Long id);

    long countByStatus(ItemStatus status);

    List<Item> findByStatusAndPendingSinceBefore(ItemStatus status, java.time.LocalDateTime cutoff);

    @Query("""
            select i from Item i
            where (:query is null or lower(i.category) like lower(concat('%', :query, '%'))
                or lower(i.location) like lower(concat('%', :query, '%'))
                or lower(i.description) like lower(concat('%', :query, '%')))
              and (:status is null or i.status = :status)
              and (:reportType is null or i.reportType = :reportType)
            """)
    Page<Item> search(@Param("query") String query, @Param("status") ItemStatus status,
                      @Param("reportType") ReportType reportType, Pageable pageable);
}