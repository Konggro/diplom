package mn.review.api.repository;

import mn.review.api.domain.CompanyRequest;
import mn.review.api.domain.RequestStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompanyRequestRepository extends JpaRepository<CompanyRequest, UUID> {
    @EntityGraph(attributePaths = {"user", "company"})
    List<CompanyRequest> findByStatusAndEmailVerifiedTrueOrderByCreatedAtAsc(RequestStatus status);

    @EntityGraph(attributePaths = {"company"})
    List<CompanyRequest> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<CompanyRequest> findFirstByUserIdAndStatusAndEmailVerifiedTrue(UUID userId, RequestStatus status);
}
