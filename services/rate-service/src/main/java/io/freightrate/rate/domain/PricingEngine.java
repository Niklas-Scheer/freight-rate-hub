package io.freightrate.rate.domain;

import io.freightrate.contracts.ChargeBasis;
import io.freightrate.contracts.Currency;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Deterministic EUR quotation math. No I/O, framework or floating-point arithmetic. */
public final class PricingEngine {
    private PricingEngine() {}
    public record Charge(String code, BigDecimal amount, Currency currency, ChargeBasis basis) {}
    public record Line(String code, BigDecimal unitAmount, Currency currency, ChargeBasis basis,
                       int units, BigDecimal eurPerUnitCurrency, BigDecimal totalEur) {}
    public record Result(List<Line> lines, BigDecimal costEur, BigDecimal markupEur, BigDecimal sellingPriceEur) {}

    public static Result calculate(List<Charge> charges, int containers, int teuPerContainer,
                                   Map<Currency, BigDecimal> eurRates, BigDecimal markupPercent) {
        if (containers < 1 || containers > 1000 || teuPerContainer < 1 || teuPerContainer > 2)
            throw new IllegalArgumentException("Invalid container quantity or TEU factor");
        if (markupPercent == null || markupPercent.signum() < 0 || markupPercent.compareTo(new BigDecimal("100")) > 0)
            throw new IllegalArgumentException("Markup must be between 0 and 100 percent");
        var lines = new ArrayList<Line>();
        var cost = BigDecimal.ZERO.setScale(2);
        for (var charge : charges) {
            if (charge.amount() == null || charge.amount().signum() < 0) throw new IllegalArgumentException("Negative or missing charge");
            var fx = charge.currency() == Currency.EUR ? BigDecimal.ONE : eurRates.get(charge.currency());
            if (fx == null || fx.signum() <= 0) throw new IllegalArgumentException("Missing positive EUR exchange rate for " + charge.currency());
            int units = switch (charge.basis()) {
                case PER_CONTAINER -> containers;
                case PER_TEU -> containers * teuPerContainer;
                case PER_SHIPMENT -> 1;
            };
            var total = money(charge.amount().multiply(BigDecimal.valueOf(units)).multiply(fx));
            lines.add(new Line(charge.code(), charge.amount(), charge.currency(), charge.basis(), units, fx, total));
            cost = cost.add(total);
        }
        var markup = money(cost.multiply(markupPercent).movePointLeft(2));
        return new Result(List.copyOf(lines), cost, markup, cost.add(markup));
    }
    private static BigDecimal money(BigDecimal value) { return value.setScale(2, RoundingMode.HALF_UP); }
}
