package io.freightrate.rate.api;

import io.freightrate.rate.domain.FreightRate;
import io.freightrate.rate.domain.PricingEngine;
import java.util.UUID;
import java.time.Instant;

public record QuoteResponse(UUID id, Instant createdAt, FreightRate rate, QuoteRequest request, PricingEngine.Result pricing) {}
