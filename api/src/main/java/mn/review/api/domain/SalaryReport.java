package mn.review.api.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/** Цалин, гэрээний нөхцөлийн мэдээлэл. Үргэлж нэрээ нууцалсан. */
@Entity
@Table(name = "salary_reports")
@Getter
@Setter
public class SalaryReport {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id")
    private Company company;
    private String authorKey;
    private String jobCategory;
    private int monthlySalary;
    private String experience;
    @Enumerated(EnumType.STRING)
    private ContractType contractType;
    private Integer contractMonths;
    private Integer probationMonths;
    private boolean hasPenaltyClause;
    private String extraDuties;
    @Enumerated(EnumType.STRING)
    private ContentStatus status = ContentStatus.PUBLISHED;
    private String flagReason;
    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;
}
