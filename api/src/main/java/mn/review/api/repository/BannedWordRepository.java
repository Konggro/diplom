package mn.review.api.repository;

import mn.review.api.domain.BannedWord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BannedWordRepository extends JpaRepository<BannedWord, UUID> {
    Optional<BannedWord> findByWord(String word);

    List<BannedWord> findAllByOrderByWordAsc();
}
