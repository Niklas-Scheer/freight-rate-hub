package io.freightrate.rate.api;

import io.freightrate.contracts.Currency;
import io.freightrate.contracts.Equipment;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Map;

public record QuoteRequest(
    @NotBlank @Pattern(regexp="[A-Z]{2}[A-Z0-9]{3}") String origin,
    @NotBlank @Pattern(regexp="[A-Z]{2}[A-Z0-9]{3}") String destination,
    @NotNull Equipment equipment,
    @NotNull LocalDate departure,
    @Min(1) @Max(1000) int containers,
    @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3, fraction=2) BigDecimal markupPercent,
    @NotNull @Size(max=3) Map<Currency, @NotNull @DecimalMin("0.000001") @DecimalMax("1000") @Digits(integer=4, fraction=6) BigDecimal> eurRates
) {}
