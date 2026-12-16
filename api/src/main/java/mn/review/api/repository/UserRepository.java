package mn.review.api.repository;

import mn.review.api.domain.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    /** Хэрэглэгчийг байгууллагын хамт уншина (хүсэлтийн гадна DTO болгоход шаардлагатай). */
    @Override
    @EntityGraph(attributePaths = {"company"})
    Optional<User> findById(UUID id);

    @EntityGraph(attributePaths = {"company"})
    Optional<User> findByPhoneHash(String phoneHash);

}
