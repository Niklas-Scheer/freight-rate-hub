package io.freightrate.contracts;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ChargeDraft(
    @NotBlank @Size(max=40) String code,
    @NotNull @DecimalMin("0.00") @Digits(integer=10, fraction=2) BigDecimal amount,
    @NotNull Currency currency,
    @NotNull ChargeBasis basis
) {}
