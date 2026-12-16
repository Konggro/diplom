package mn.review.api.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/** Ярилцлагын туршлага. */
@Entity
@Table(name = "interview_experiences")
@Getter
@Setter
public class InterviewExperience {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id")
    private Company company;
    private String authorKey;
    private String position;
    private String stages;
    private String questions;
    private int difficulty;
    @Enumerated(EnumType.STRING)
    private InterviewResult result;
    private boolean isAnonymous = true;
    private String authorName;
    @Enumerated(EnumType.STRING)
    private ContentStatus status = ContentStatus.PUBLISHED;
    private String flagReason;
    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;
}
