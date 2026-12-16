package mn.review.api.repository;

import mn.review.api.domain.Company;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompanyRepository extends JpaRepository<Company, UUID>, JpaSpecificationExecutor<Company> {
    Optional<Company> findBySlug(String slug);

    Optional<Company> findByRegisterNumber(String registerNumber);

    long countByIsActiveTrue();

    boolean existsBySlug(String slug);

    List<Company> findBySlugIn(List<String> slugs);

    List<Company> findAllByOrderByNameAsc();
}
