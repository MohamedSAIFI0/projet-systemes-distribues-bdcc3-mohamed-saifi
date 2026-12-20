package saifi.net.creditservice.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import saifi.net.creditservice.entities.CreditRequest;

import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    Optional<CreditRequest> findByReference(String reference);
    List<CreditRequest> findByClientIdOrderByCreatedAtDesc(String clientId);
    List<CreditRequest> findAllByOrderByCreatedAtDesc();
}
