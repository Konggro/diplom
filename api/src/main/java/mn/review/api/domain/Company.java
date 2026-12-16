package mn.review.api.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/** Ажил олгогч байгууллага. Оноо (overallScore) нь ScoreService-ээр шинэчлэгдэнэ. */
@Entity
@Table(name = "companies")
@Getter
@Setter
public class Company {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String slug;
    private String name;
    private String registerNumber;
    private String industry;
    private String location;
    private String size;
    private String description;
    private String logoUrl;
    private String website;
    private String emailDomain;
    private boolean isActive = true;
    private boolean isVerified;
    private Double overallScore;
    private int reviewCount;
    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;
}
