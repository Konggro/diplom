package mn.review.api.repository;

import mn.review.api.domain.Criterion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CriterionRepository extends JpaRepository<Criterion, UUID> {
    List<Criterion> findAllByOrderBySortOrderAsc();
}
