package io.freightrate.contracts;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RateDraft(
    @NotBlank @Size(max=100) String carrier,
    @NotBlank @Pattern(regexp="[A-Z]{2}[A-Z0-9]{3}") String origin,
    @NotBlank @Pattern(regexp="[A-Z]{2}[A-Z0-9]{3}") String destination,
    @NotNull Equipment equipment,
    @NotNull LocalDate validFrom,
    @NotNull LocalDate validTo,
    @Min(1) @Max(365) int transitDays,
    @NotNull @DecimalMin("0.01") @Digits(integer=10, fraction=2) BigDecimal baseAmount,
    @NotNull Currency currency,
    @NotNull @Size(max=50) List<@NotNull @Valid ChargeDraft> charges,
    @Size(max=150) String externalReference
) {}
