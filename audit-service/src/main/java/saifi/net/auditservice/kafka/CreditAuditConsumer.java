package saifi.net.auditservice.kafka;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import saifi.net.auditservice.dto.CreditEvent;
import saifi.net.auditservice.services.AuditService;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
public class CreditAuditConsumer {

    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public CreditAuditConsumer(AuditService auditService, ObjectMapper objectMapper) {
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = {
                    "${app.kafka.topics.credit-created}",
                    "${app.kafka.topics.credit-decided}"
            },
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consume(String payload) {
        CreditEvent event = objectMapper.readValue(payload, CreditEvent.class);
        boolean created = auditService.recordEvent(event);
        if (created) {
            log.info("Audit entry recorded for {} reference {} (eventId={})",
                    event.eventType(), event.reference(), event.eventId());
        }
    }
}
