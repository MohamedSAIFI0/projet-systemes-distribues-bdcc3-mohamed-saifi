package saifi.net.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "telegram_links")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TelegramLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String clientId;

    @Column(nullable = false, length = 150)
    private String clientName;

    @Column(nullable = false, unique = true, length = 64)
    private String telegramUserId;

    @Column(length = 100)
    private String telegramUsername;

    @Column(nullable = false)
    private Instant linkedAt;
}
