import io.freightrate.contracts.Currency;
import io.freightrate.contracts.ChargeBasis;
import io.freightrate.rate.domain.PricingEngine;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Runs without Maven, Spring or JUnit; not a substitute for the full suite. */
public class PricingCheck {
    private static BigDecimal d(String x){return new BigDecimal(x);}
    private static void equal(BigDecimal actual,String expected){if(actual.compareTo(d(expected))!=0)throw new AssertionError(actual+" != "+expected);}
    public static void main(String[] args){
        var lines=List.of(new PricingEngine.Charge("OCEAN",d("1800"),Currency.USD,ChargeBasis.PER_CONTAINER),
            new PricingEngine.Charge("BAF",d("125"),Currency.USD,ChargeBasis.PER_TEU),
            new PricingEngine.Charge("DOC",d("50"),Currency.EUR,ChargeBasis.PER_SHIPMENT));
        var result=PricingEngine.calculate(lines,3,2,Map.of(Currency.USD,d("0.92")),d("10"));
        equal(result.costEur(),"5708.00");equal(result.markupEur(),"570.80");equal(result.sellingPriceEur(),"6278.80");
        if(!result.lines().stream().map(PricingEngine.Line::units).toList().equals(List.of(3,6,1)))throw new AssertionError("Units");
        try{PricingEngine.calculate(lines,1,1,Map.of(),d("0"));throw new AssertionError("Missing FX accepted");}catch(IllegalArgumentException expected){}
        var rounded=PricingEngine.calculate(List.of(new PricingEngine.Charge("X",d("0.01"),Currency.USD,ChargeBasis.PER_CONTAINER)),1,1,Map.of(Currency.USD,d("0.5")),d("0"));
        equal(rounded.costEur(),"0.01");
        System.out.println("Pricing checks passed: units, mixed FX, markup, missing FX, half-up rounding.");
    }
}
