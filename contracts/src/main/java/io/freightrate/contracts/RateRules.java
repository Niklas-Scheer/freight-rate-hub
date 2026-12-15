package io.freightrate.contracts;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

/** Business invariants shared by both API boundaries, independent of Spring. */
public final class RateRules {
    private RateRules() {}
    public static List<String> violations(RateDraft rate) {
        var errors = new ArrayList<String>();
        if (rate.validFrom() != null && rate.validTo() != null && rate.validTo().isBefore(rate.validFrom()))
            errors.add("validTo must not be before validFrom");
        if (rate.origin() != null && rate.origin().equals(rate.destination()))
            errors.add("Origin and destination must differ");
        var codes = new HashSet<String>();
        if (rate.charges() != null) for (var charge : rate.charges()) {
            if (charge != null && charge.code() != null) {
                var code = charge.code().strip().toUpperCase(Locale.ROOT);
                if (code.equals("OCEAN")) errors.add("OCEAN is reserved for base freight");
                if (!codes.add(code)) errors.add("Duplicate surcharge: " + charge.code());
            }
        }
        if (rate.externalReference() != null && rate.externalReference().isBlank())
            errors.add("externalReference must be omitted or non-blank");
        return List.copyOf(errors);
    }
}
