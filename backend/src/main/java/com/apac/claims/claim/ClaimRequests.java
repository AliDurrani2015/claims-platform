package com.apac.claims.claim;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Request bodies. Who is asking always comes from the token, never from here. */
public final class ClaimRequests {
    private ClaimRequests() { }

    public record Submit(
            @NotNull ClaimType type,
            @NotNull Market market,
            @NotBlank @Size(max = 40) String policyNumber,
            @NotNull @PastOrPresent LocalDate incidentDate,
            @NotBlank @Size(max = 2000) String description,
            @NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal estimatedAmount) { }

    public record Question(@NotBlank @Size(max = 1000) String question) { }

    public record Answer(@NotBlank @Size(max = 2000) String answer) { }

    public record Amount(@NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal amount) { }

    public record Reason(@NotBlank @Size(max = 1000) String reason) { }
}
