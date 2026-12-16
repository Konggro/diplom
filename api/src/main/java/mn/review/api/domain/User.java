package mn.review.api.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

/** Хэрэглэгч. Утасны дугаарыг ил хэлбэрээр бус, зөвхөн HMAC хэшээр хадгална. */
@Entity
@Table(name = "users")
@Getter
@Setter
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String phoneHash;
    private String phoneLast4;
    private String displayName;
    @Enumerated(EnumType.STRING)
    private Role role = Role.USER;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private Company company;
    private boolean isBlocked;
    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;
}
