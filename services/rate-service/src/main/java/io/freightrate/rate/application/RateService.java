package io.freightrate.rate.application;

import io.freightrate.contracts.*;
import io.freightrate.rate.domain.FreightRate;
import io.freightrate.rate.persistence.RateRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
public class RateService {
    private final RateRepository rates;
    public RateService(RateRepository rates) { this.rates = rates; }

    @Transactional
    public FreightRate create(RateDraft draft) {
        var errors = RateRules.violations(draft);
        if (!errors.isEmpty()) throw new IllegalArgumentException(String.join("; ", errors));
        var d = normalize(draft);
        var id = UUID.randomUUID();
        if (rates.insert(id, d) == 1) return rates.find(id).orElseThrow();
        var existing = rates.findByReference(d.externalReference()).orElseThrow();
        if (!existing.draft().equals(d)) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "External reference already belongs to different data; use a new version reference");
        return existing;
    }
    @Transactional(readOnly=true)
    public List<FreightRate> list() { return rates.list(); }
    @Transactional
    public void retire(UUID id) {
        if (rates.retire(id) == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Rate not found");
    }
    private RateDraft normalize(RateDraft d) {
        var charges = d.charges().stream().map(c -> new ChargeDraft(c.code().strip(), c.amount().setScale(2, RoundingMode.UNNECESSARY), c.currency(), c.basis())).toList();
        return new RateDraft(d.carrier().strip(), d.origin(), d.destination(), d.equipment(), d.validFrom(), d.validTo(),
            d.transitDays(), d.baseAmount().setScale(2, RoundingMode.UNNECESSARY), d.currency(), charges,
            d.externalReference() == null ? null : d.externalReference().strip());
    }
}
