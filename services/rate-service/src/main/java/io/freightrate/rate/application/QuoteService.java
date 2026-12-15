package io.freightrate.rate.application;

import io.freightrate.contracts.ChargeBasis;
import io.freightrate.rate.api.*;
import io.freightrate.rate.domain.FreightRate;
import io.freightrate.rate.domain.PricingEngine;
import io.freightrate.rate.persistence.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;

@Service
public class QuoteService {
    private final RateRepository rates;
    private final QuoteRepository quotes;
    public QuoteService(RateRepository rates, QuoteRepository quotes) { this.rates=rates; this.quotes=quotes; }
    @Transactional(readOnly=true)
    public ComparisonResponse compare(QuoteRequest q) {
        var offers = new ArrayList<ComparisonResponse.Offer>();
        var skipped = new ArrayList<ComparisonResponse.Skipped>();
        for (var rate : rates.matching(q)) {
            try { offers.add(new ComparisonResponse.Offer(rate, price(rate,q))); }
            catch (IllegalArgumentException ex) { skipped.add(new ComparisonResponse.Skipped(rate.id(), rate.draft().carrier(), ex.getMessage())); }
        }
        offers.sort(Comparator.comparing(o -> o.pricing().costEur()));
        return new ComparisonResponse(offers, skipped);
    }
    @Transactional
    public QuoteResponse create(CreateQuoteRequest input) {
        var rate = rates.lock(input.rateId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Rate not found"));
        var q = input.request(); var d = rate.draft();
        if (!rate.active() || !d.origin().equals(q.origin()) || !d.destination().equals(q.destination()) || d.equipment()!=q.equipment()
            || q.departure().isBefore(d.validFrom()) || q.departure().isAfter(d.validTo()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Rate no longer matches the quotation request");
        var quote = new QuoteResponse(UUID.randomUUID(), Instant.now(), rate, q, price(rate,q));
        quotes.insert(quote);
        return quote;
    }
    @Transactional(readOnly=true)
    public QuoteResponse find(UUID id) {
        return quotes.find(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Quotation not found"));
    }
    private PricingEngine.Result price(FreightRate rate, QuoteRequest q) {
        var d=rate.draft(); var charges=new ArrayList<PricingEngine.Charge>();
        charges.add(new PricingEngine.Charge("OCEAN",d.baseAmount(),d.currency(),ChargeBasis.PER_CONTAINER));
        d.charges().forEach(c -> charges.add(new PricingEngine.Charge(c.code(),c.amount(),c.currency(),c.basis())));
        return PricingEngine.calculate(charges,q.containers(),d.equipment().teu(),q.eurRates(),q.markupPercent());
    }
}
