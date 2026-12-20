package saifi.net.creditservice.dto;

import java.time.LocalDate;

public record DashboardResponse(
        long enAttente,
        long acceptees,
        long refusees,
        long total,
        double delaiMoyenSecondes,
        double delaiMoyenMinutes,
        long angularCount,
        long telegramCount,
        LocalDate from,
        LocalDate to
) {
}
