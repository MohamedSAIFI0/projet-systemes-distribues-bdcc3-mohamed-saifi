package saifi.net.notificationservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "notifications")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String eventId;

    @Column(nullable = false, length = 32)
    private String reference;

    @Column(nullable = false, length = 100)
    private String clientId;

    @Column(nullable = false, length = 20)
    private String statut;

    @Column(length = 500)
    private String motif;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(precision = 15, scale = 2)
    private BigDecimal montant;

    private Integer dureeMois;

    @Column(length = 20)
    private String canal;

    @Column(nullable = false)
    private boolean readFlag;

    @Column(nullable = false)
    private Instant createdAt;
}
