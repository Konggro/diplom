package mn.review.api.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.UUID;

/** Үнэлгээний нэг шалгуурт өгсөн од (1--5). */
@Entity
@Table(name = "review_ratings")
@Getter
@Setter
@NoArgsConstructor
public class ReviewRating {
    @EmbeddedId
    private Key id = new Key();
    @MapsId("reviewId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_id")
    private Review review;
    @MapsId("criterionId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "criterion_id")
    private Criterion criterion;
    private int stars;

    public ReviewRating(Review review, Criterion criterion, int stars) {
        this.review = review;
        this.criterion = criterion;
        this.stars = stars;
    }

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    public static class Key implements Serializable {
        private UUID reviewId;
        private UUID criterionId;

        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && java.util.Objects.equals(reviewId, k.reviewId) && java.util.Objects.equals(criterionId, k.criterionId);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(reviewId, criterionId);
        }
    }
}
