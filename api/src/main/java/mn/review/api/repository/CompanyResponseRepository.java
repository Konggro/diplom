package mn.review.api.repository;

import mn.review.api.domain.CompanyResponse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CompanyResponseRepository extends JpaRepository<CompanyResponse, UUID> {
    Optional<CompanyResponse> findByReviewId(UUID reviewId);

    void deleteByReviewId(UUID reviewId);
}
