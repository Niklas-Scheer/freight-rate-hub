package io.freightrate.importer.application;
import org.junit.jupiter.api.Test;
import java.io.StringReader;
import static org.assertj.core.api.Assertions.*;
class CsvRateReaderTest {
    private static final String HEADER="reference,carrier,origin,destination,equipment,valid_from,valid_to,transit_days,base_amount,currency,baf,doc_fee\n";
    @Test void supportsQuotedCarrierAndReportsInvalidRowsSeparately() throws Exception {
        var rows=new CsvRateReader().read(new StringReader(HEADER+"r1,\"Ocean, Inc.\",DEHAM,CNSHA,HIGH_CUBE_40,2026-01-01,2030-01-01,30,1800,USD,100,50\n"+
            "r2,Broken,DEHAM,CNSHA,HIGH_CUBE_40,not-a-date,2030-01-01,30,1800,USD,,\n"));
        assertThat(rows).hasSize(2);assertThat(rows.getFirst().draft().carrier()).isEqualTo("Ocean, Inc.");
        assertThat(rows.getFirst().draft().charges()).hasSize(2);assertThat(rows.get(1).errors()).isNotEmpty();
    }
    @Test void rejectsMissingHeader(){assertThatThrownBy(()->new CsvRateReader().read(new StringReader("carrier\nX\n"))).isInstanceOf(IllegalArgumentException.class);}
}
