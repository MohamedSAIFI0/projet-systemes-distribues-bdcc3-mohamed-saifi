package saifi.net.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "credit_requests")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CreditRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String reference;

    @Column(nullable = false, length = 100)
    private String clientId;

    @Column(nullable = false, length = 150)
    private String clientName;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal montant;

    @Column(nullable = false)
    private Integer dureeMois;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CreditChannel canal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CreditStatus statut;

    @Column(length = 500)
    private String motifDecision;

    @Column(length = 150)
    private String decidedBy;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant decidedAt;
}
