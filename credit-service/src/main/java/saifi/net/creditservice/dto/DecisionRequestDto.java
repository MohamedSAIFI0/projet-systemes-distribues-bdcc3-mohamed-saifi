package saifi.net.creditservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import saifi.net.creditservice.entities.CreditStatus;

public record DecisionRequestDto(
        @NotNull(message = "La décision est obligatoire")
        CreditStatus statut,

        @NotBlank(message = "Le motif est obligatoire")
        @Size(min = 3, max = 500, message = "Le motif doit contenir entre 3 et 500 caractères")
        String motif
) {
}
