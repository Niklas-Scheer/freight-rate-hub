package io.freightrate.importer.application;
import io.freightrate.importer.integration.ExternalClients;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class ImportServiceTest {
    @Test void flagsSemanticErrorsBeforeApproval(){
        try(var factory=Validation.buildDefaultValidatorFactory()){
            var service=new ImportService(new CsvRateReader(),mock(ExternalClients.class),factory.getValidator());
            var csv="reference,carrier,origin,destination,equipment,valid_from,valid_to,transit_days,base_amount,currency\n"+
                "r1,Example,DEHAM,DEHAM,HIGH_CUBE_40,2030-01-01,2026-01-01,30,1800,USD\n";
            var result=service.csv(new MockMultipartFile("file","rates.csv","text/csv",csv.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            assertThat(result.rows().getFirst().errors()).hasSize(2);
        }
    }
}
