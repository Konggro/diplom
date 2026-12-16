package mn.review.api.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/** Байгууллага бүртгүүлэх хүсэлт. Баримтыг шийдвэр гарсны дараа устгана. */
@Entity
@Table(name = "company_requests")
@Getter
@Setter
public class CompanyRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private Company company;
    private String companyName;
    private String registerNumber;
    private String industry;
    private String location;
    private String website;
    private String officialEmail;
    private boolean emailVerified;
    private Instant registryIssuedAt;
    private String registryDocPath;
    @Enumerated(EnumType.STRING)
    private AuthDocType authDocType;
    private String authDocPath;
    @Enumerated(EnumType.STRING)
    private RequestStatus status = RequestStatus.PENDING;
    private String rejectReason;
    private Instant decidedAt;
    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;
}
