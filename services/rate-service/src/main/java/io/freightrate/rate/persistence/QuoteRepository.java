package io.freightrate.rate.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.freightrate.rate.api.QuoteResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public class QuoteRepository {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    public QuoteRepository(JdbcTemplate jdbc, ObjectMapper json) { this.jdbc=jdbc; this.json=json; }
    public void insert(QuoteResponse quote) {
        try {
            jdbc.update("INSERT INTO quotation (id, rate_id, snapshot) VALUES (?,?,CAST(? AS jsonb))",
                quote.id(), quote.rate().id(), json.writeValueAsString(quote));
        } catch (JsonProcessingException e) { throw new IllegalStateException("Cannot serialize quotation", e); }
    }
    public Optional<QuoteResponse> find(UUID id) {
        return jdbc.query("SELECT snapshot::text FROM quotation WHERE id=?", (rs,row) -> {
            try { return json.readValue(rs.getString(1), QuoteResponse.class); }
            catch (JsonProcessingException e) { throw new IllegalStateException("Cannot read quotation", e); }
        }, id).stream().findFirst();
    }
}
