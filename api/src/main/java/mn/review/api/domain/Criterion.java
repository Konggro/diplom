package mn.review.api.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/** Үнэлгээний шалгуур (Ш1--Ш7). pairwise нь AHP хос харьцуулалтын матрицын харгалзах мөр. */
@Entity
@Table(name = "criteria")
@Getter
@Setter
public class Criterion {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String code;
    @Column(name = "key")
    private String key;
    private String name;
    private int sortOrder;
    private double weight;
    private double idealValue = 5;
    @Column(name = "anti_ideal_value")
    private double antiIdeal = 1;
    private double[] pairwise;
}
