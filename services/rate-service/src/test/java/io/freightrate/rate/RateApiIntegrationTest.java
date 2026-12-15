package io.freightrate.rate;
import io.freightrate.contracts.*;
import io.freightrate.contracts.Currency;
import io.freightrate.rate.api.*;
import io.freightrate.rate.domain.FreightRate;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.containers.PostgreSQLContainer;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest @AutoConfigureMockMvc @Testcontainers(disabledWithoutDocker=true)
class RateApiIntegrationTest {
    @Container static PostgreSQLContainer<?> db=new PostgreSQLContainer<>("postgres:16-alpine");
    @DynamicPropertySource static void database(DynamicPropertyRegistry r){
        r.add("spring.datasource.url",db::getJdbcUrl);r.add("spring.datasource.username",db::getUsername);r.add("spring.datasource.password",db::getPassword);
    }
    @Autowired MockMvc mvc; @Autowired ObjectMapper json;
    @Test void filtersDatesAndSortsByPrice() throws Exception {
        mvc.perform(post("/api/quotes/compare").contentType("application/json").content(json.writeValueAsString(request("DEHAM","CNSHA"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.offers.length()").value(3))
            .andExpect(jsonPath("$.offers[0].rate.draft.carrier").value("Northwind Ocean"));
    }
    @Test void importIsIdempotentAndQuoteSurvivesRetirement() throws Exception {
        var d=new RateDraft("Test Carrier","DEHAM","USNYC",Equipment.HIGH_CUBE_40,LocalDate.parse("2026-01-01"),LocalDate.parse("2030-01-01"),20,
            new BigDecimal("100"),Currency.EUR,List.of(),"test:"+UUID.randomUUID());
        var first=create(d);var second=create(d);assertThat(second.id()).isEqualTo(first.id());
        var changed=new RateDraft(d.carrier(),d.origin(),d.destination(),d.equipment(),d.validFrom(),d.validTo(),d.transitDays(),new BigDecimal("101"),d.currency(),d.charges(),d.externalReference());
        mvc.perform(post("/api/rates").contentType("application/json").content(json.writeValueAsString(changed))).andExpect(status().isConflict());
        var quote=mvc.perform(post("/api/quotes").contentType("application/json").content(json.writeValueAsString(new CreateQuoteRequest(first.id(),request("DEHAM","USNYC")))))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        var saved=json.readValue(quote,QuoteResponse.class);
        mvc.perform(post("/api/rates/"+first.id()+"/retire")).andExpect(status().isNoContent());
        mvc.perform(get("/api/quotes/"+saved.id())).andExpect(status().isOk()).andExpect(jsonPath("$.pricing.costEur").value(100));
        mvc.perform(post("/api/quotes").contentType("application/json").content(json.writeValueAsString(new CreateQuoteRequest(first.id(),request("DEHAM","USNYC")))))
            .andExpect(status().isConflict());
    }
    private FreightRate create(RateDraft d)throws Exception{return json.readValue(mvc.perform(post("/api/rates").contentType("application/json").content(json.writeValueAsString(d)))
        .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(),FreightRate.class);}
    private QuoteRequest request(String origin,String destination){return new QuoteRequest(origin,destination,Equipment.HIGH_CUBE_40,LocalDate.parse("2027-01-12"),1,BigDecimal.TEN,Map.of(Currency.USD,new BigDecimal("0.92")));}
}
