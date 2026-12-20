package saifi.net.creditservice.events;

import saifi.net.creditservice.dto.CreditEvent;

public record CreditDomainEvent(
        String topic,
        CreditEvent payload
) {
}
