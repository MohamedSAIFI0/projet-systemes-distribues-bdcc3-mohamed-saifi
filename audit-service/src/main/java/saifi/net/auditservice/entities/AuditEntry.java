package saifi.net.auditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "audit_entries")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String eventId;

    @Column(nullable = false, length = 40)
    private String eventType;

    @Column(nullable = false, length = 32)
    private String reference;

    @Column(length = 100)
    private String clientId;

    @Column(length = 150)
    private String clientName;

    @Column(length = 150)
    private String actor;

    @Column(length = 20)
    private String canal;

    @Column(length = 20)
    private String statut;

    @Column(precision = 15, scale = 2)
    private BigDecimal montant;

    private Integer dureeMois;

    @Column(length = 500)
    private String motif;

    @Column(nullable = false)
    private Instant occurredAt;

    @Column(nullable = false)
    private Instant recordedAt;
}
