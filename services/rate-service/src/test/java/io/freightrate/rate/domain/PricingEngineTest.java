package io.freightrate.rate.domain;
import io.freightrate.contracts.ChargeBasis;
import io.freightrate.contracts.Currency;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
class PricingEngineTest {
    private static BigDecimal d(String x){return new BigDecimal(x);}
    @Test void calculatesMixedCurrenciesAndUnits() {
        var charges=List.of(new PricingEngine.Charge("OCEAN",d("1800"),Currency.USD,ChargeBasis.PER_CONTAINER),
            new PricingEngine.Charge("BAF",d("125"),Currency.USD,ChargeBasis.PER_TEU),
            new PricingEngine.Charge("DOC",d("50"),Currency.EUR,ChargeBasis.PER_SHIPMENT));
        var result=PricingEngine.calculate(charges,3,2,Map.of(Currency.USD,d("0.92")),d("10"));
        assertThat(result.lines()).extracting(PricingEngine.Line::units).containsExactly(3,6,1);
        assertThat(result.costEur()).isEqualByComparingTo("5708.00");
        assertThat(result.markupEur()).isEqualByComparingTo("570.80");
        assertThat(result.sellingPriceEur()).isEqualByComparingTo("6278.80");
    }
    @Test void missingFxIsNeverSilentlyAssumed() {
        var charge=new PricingEngine.Charge("OCEAN",d("100"),Currency.USD,ChargeBasis.PER_CONTAINER);
        assertThatThrownBy(()->PricingEngine.calculate(List.of(charge),1,1,Map.of(),d("0")))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("USD");
    }
    @Test void roundsEachLineHalfUpAndUsesEuroIdentity() {
        var result=PricingEngine.calculate(List.of(new PricingEngine.Charge("X",d("0.01"),Currency.USD,ChargeBasis.PER_CONTAINER),
            new PricingEngine.Charge("Y",d("1"),Currency.EUR,ChargeBasis.PER_CONTAINER)),1,1,
            Map.of(Currency.USD,d("0.5"),Currency.EUR,d("2")),d("0"));
        assertThat(result.costEur()).isEqualByComparingTo("1.01");
    }
}
