package mn.review.api.repository;

import mn.review.api.domain.ContentStatus;
import mn.review.api.domain.SalaryReport;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SalaryReportRepository extends JpaRepository<SalaryReport, UUID> {
    long countByStatus(ContentStatus status);

    List<SalaryReport> findByCompanyIdAndStatus(UUID companyId, ContentStatus status);

    Optional<SalaryReport> findByIdAndAuthorKeyAndStatusIn(UUID id, String authorKey, Collection<ContentStatus> statuses);

    Optional<SalaryReport> findFirstByCompanyIdAndAuthorKeyAndStatusInAndCreatedAtAfter(UUID companyId, String authorKey, Collection<ContentStatus> statuses, Instant since);

    @EntityGraph(attributePaths = {"company"})
    List<SalaryReport> findByAuthorKeyInOrderByCreatedAtDesc(Collection<String> keys);

    @EntityGraph(attributePaths = {"company"})
    List<SalaryReport> findByStatusOrderByCreatedAtAsc(ContentStatus status);

    @Modifying
    @Query("update SalaryReport s set s.status = mn.review.api.domain.ContentStatus.ARCHIVED where s.company.id = :companyId and s.authorKey = :key and s.status in :open and s.createdAt >= :since")
    int archiveOpen(@Param("companyId") UUID companyId, @Param("key") String key, @Param("open") Collection<ContentStatus> open, @Param("since") Instant since);
}
