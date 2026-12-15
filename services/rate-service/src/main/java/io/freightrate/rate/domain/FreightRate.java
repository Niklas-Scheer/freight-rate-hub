package io.freightrate.rate.domain;

import io.freightrate.contracts.RateDraft;
import java.util.UUID;
public record FreightRate(UUID id, boolean active, RateDraft draft) {}
