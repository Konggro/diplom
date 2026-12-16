package mn.review.api.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Байгууллагын үнэлгээ. Зохиогчийг хэрэглэгчтэй гадаад түлхүүрээр бус, authorKey-ээр холбоно. */
@Entity
@Table(name = "reviews")
@Getter
@Setter
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id")
    private Company company;
    private String authorKey;
    private String jobTitle;
    @Enumerated(EnumType.STRING)
    private EmploymentStatus employmentStatus;
    private String pros;
    private String cons;
    private boolean isAnonymous = true;
    private String authorName;
    @Enumerated(EnumType.STRING)
    private ContentStatus status = ContentStatus.PUBLISHED;
    private String flagReason;
    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;
    @UpdateTimestamp
    private Instant updatedAt;
    @OneToMany(mappedBy = "review", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReviewRating> ratings = new ArrayList<>();
    @OneToOne(mappedBy = "review", fetch = FetchType.LAZY)
    private CompanyResponse response;
}
