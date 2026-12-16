package mn.review.api.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/** Агуулгын шүүлтүүрийн хориотой үг. */
@Entity
@Table(name = "banned_words")
@Getter
@Setter
public class BannedWord {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String word;
    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;
}
