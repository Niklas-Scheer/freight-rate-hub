package io.freightrate.rate.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
public record CreateQuoteRequest(@NotNull UUID rateId, @NotNull @Valid QuoteRequest request) {}
