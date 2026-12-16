package mn.review.api.repository;

import mn.review.api.domain.ContentStatus;
import mn.review.api.domain.Review;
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

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    @EntityGraph(attributePaths = {"ratings", "ratings.criterion"})
    List<Review> findByCompanyIdAndStatus(UUID companyId, ContentStatus status);

    @EntityGraph(attributePaths = {"ratings", "ratings.criterion", "response"})
    List<Review> findByCompanyIdAndStatusOrderByCreatedAtDesc(UUID companyId, ContentStatus status);

    @EntityGraph(attributePaths = {"ratings", "ratings.criterion"})
    Optional<Review> findByIdAndAuthorKeyAndStatusIn(UUID id, String authorKey, Collection<ContentStatus> statuses);

    Optional<Review> findFirstByCompanyIdAndAuthorKeyAndStatusInAndCreatedAtAfter(UUID companyId, String authorKey, Collection<ContentStatus> statuses, Instant since);

    @EntityGraph(attributePaths = {"company"})
    List<Review> findByAuthorKeyInOrderByCreatedAtDesc(Collection<String> keys);

    @EntityGraph(attributePaths = {"company", "ratings"})
    List<Review> findTop30ByStatusOrderByCreatedAtDesc(ContentStatus status);

    long countByStatus(ContentStatus status);

    @EntityGraph(attributePaths = {"company", "ratings", "ratings.criterion"})
    List<Review> findByStatusOrderByCreatedAtAsc(ContentStatus status);

    @Modifying
    @Query("update Review r set r.status = mn.review.api.domain.ContentStatus.ARCHIVED where r.company.id = :companyId and r.authorKey = :key and r.status in :open and r.createdAt >= :since")
    int archiveOpen(@Param("companyId") UUID companyId, @Param("key") String key, @Param("open") Collection<ContentStatus> open, @Param("since") Instant since);

    @Modifying
    @Query("update Review r set r.isAnonymous = true, r.authorName = null where r.authorKey in :keys")
    int anonymize(@Param("keys") Collection<String> keys);

    /** Сайтын бүх нийтлэгдсэн үнэлгээний шалгуур тус бүрийн дундаж: [criterionId, avg]. */
    @Query("select rr.criterion.id, avg(rr.stars) from ReviewRating rr where rr.review.status = mn.review.api.domain.ContentStatus.PUBLISHED group by rr.criterion.id")
    List<Object[]> siteAverages();
}
