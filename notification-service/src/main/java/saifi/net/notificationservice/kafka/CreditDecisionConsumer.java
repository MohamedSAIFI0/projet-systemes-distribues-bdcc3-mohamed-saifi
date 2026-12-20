package saifi.net.notificationservice.kafka;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import saifi.net.notificationservice.dto.CreditEvent;
import saifi.net.notificationservice.services.NotificationService;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
public class CreditDecisionConsumer {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public CreditDecisionConsumer(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "${app.kafka.topics.credit-decided}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(String payload) {
        CreditEvent event = objectMapper.readValue(payload, CreditEvent.class);
        boolean created = notificationService.recordDecisionEvent(event);
        if (created) {
            log.info("Notification created for reference {} (eventId={})", event.reference(), event.eventId());
        }
    }
}
