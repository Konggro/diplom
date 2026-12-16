package mn.review.api.repository;

import mn.review.api.domain.ContentStatus;
import mn.review.api.domain.InterviewExperience;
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

public interface InterviewRepository extends JpaRepository<InterviewExperience, UUID> {
    List<InterviewExperience> findByCompanyIdAndStatusOrderByCreatedAtDesc(UUID companyId, ContentStatus status);

    long countByCompanyIdAndStatus(UUID companyId, ContentStatus status);

    long countByStatus(ContentStatus status);

    Optional<InterviewExperience> findByIdAndAuthorKeyAndStatusIn(UUID id, String authorKey, Collection<ContentStatus> statuses);

    Optional<InterviewExperience> findFirstByCompanyIdAndAuthorKeyAndStatusInAndCreatedAtAfter(UUID companyId, String authorKey, Collection<ContentStatus> statuses, Instant since);

    @EntityGraph(attributePaths = {"company"})
    List<InterviewExperience> findByAuthorKeyInOrderByCreatedAtDesc(Collection<String> keys);

    @EntityGraph(attributePaths = {"company"})
    List<InterviewExperience> findByStatusOrderByCreatedAtAsc(ContentStatus status);

    @Modifying
    @Query("update InterviewExperience i set i.status = mn.review.api.domain.ContentStatus.ARCHIVED where i.company.id = :companyId and i.authorKey = :key and i.status in :open and i.createdAt >= :since")
    int archiveOpen(@Param("companyId") UUID companyId, @Param("key") String key, @Param("open") Collection<ContentStatus> open, @Param("since") Instant since);

    @Modifying
    @Query("update InterviewExperience i set i.isAnonymous = true, i.authorName = null where i.authorKey in :keys")
    int anonymize(@Param("keys") Collection<String> keys);
}
