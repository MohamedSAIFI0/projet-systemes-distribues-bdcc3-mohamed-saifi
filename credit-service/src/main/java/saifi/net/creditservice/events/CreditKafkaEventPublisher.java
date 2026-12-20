package saifi.net.creditservice.events;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
public class CreditKafkaEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public CreditKafkaEventPublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCreditEvent(CreditDomainEvent domainEvent) {
        String key = domainEvent.payload().reference();
        String json = objectMapper.writeValueAsString(domainEvent.payload());
        kafkaTemplate.send(domainEvent.topic(), key, json)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish {} for reference {} to topic {}",
                                domainEvent.payload().eventType(), key, domainEvent.topic(), ex);
                    } else {
                        log.info("Published {} (eventId={}) for reference {} to topic {}",
                                domainEvent.payload().eventType(),
                                domainEvent.payload().eventId(),
                                key,
                                domainEvent.topic());
                    }
                });
    }
}
