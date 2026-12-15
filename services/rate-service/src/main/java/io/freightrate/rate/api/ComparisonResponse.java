package io.freightrate.rate.api;

import io.freightrate.rate.domain.FreightRate;
import io.freightrate.rate.domain.PricingEngine;
import java.util.List;
import java.util.UUID;
public record ComparisonResponse(List<Offer> offers, List<Skipped> skipped) {
    public record Offer(FreightRate rate, PricingEngine.Result pricing) {}
    public record Skipped(UUID rateId, String carrier, String reason) {}
}
