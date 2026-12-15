package io.freightrate.rate.persistence;

import io.freightrate.contracts.*;
import io.freightrate.contracts.Currency;
import io.freightrate.rate.domain.FreightRate;
import io.freightrate.rate.api.QuoteRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

@Repository
public class RateRepository {
    private final JdbcTemplate jdbc;
    public RateRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public int insert(UUID id, RateDraft d) {
        int inserted = jdbc.update("""
            INSERT INTO freight_rate (id, carrier, origin, destination, equipment, valid_from, valid_to,
                transit_days, base_amount, currency, external_reference) VALUES (?,?,?,?,?,?,?,?,?,?,?)
            ON CONFLICT (external_reference) DO NOTHING
            """, id, d.carrier(), d.origin(), d.destination(), d.equipment().name(), d.validFrom(), d.validTo(),
            d.transitDays(), d.baseAmount(), d.currency().name(), d.externalReference());
        if (inserted == 1) for (int position = 0; position < d.charges().size(); position++) {
            var c = d.charges().get(position);
            jdbc.update("INSERT INTO rate_charge (rate_id, position, code, amount, currency, basis) VALUES (?,?,?,?,?,?)",
                id, position, c.code(), c.amount(), c.currency().name(), c.basis().name());
        }
        return inserted;
    }
    public Optional<FreightRate> find(UUID id) {
        return hydrate(jdbc.query("SELECT * FROM freight_rate WHERE id = ?", this::mapRate, id)).stream().findFirst();
    }
    public Optional<FreightRate> findByReference(String reference) {
        return hydrate(jdbc.query("SELECT * FROM freight_rate WHERE external_reference = ?", this::mapRate, reference)).stream().findFirst();
    }
    public List<FreightRate> list() {
        return hydrate(jdbc.query("SELECT * FROM freight_rate ORDER BY created_at DESC, id LIMIT 200", this::mapRate));
    }
    public List<FreightRate> matching(QuoteRequest q) {
        return hydrate(jdbc.query("""
            SELECT * FROM freight_rate WHERE active AND origin=? AND destination=? AND equipment=?
                AND valid_from<=? AND valid_to>=? ORDER BY carrier, id
            """, this::mapRate, q.origin(), q.destination(), q.equipment().name(), q.departure(), q.departure()));
    }
    public Optional<FreightRate> lock(UUID id) {
        return hydrate(jdbc.query("SELECT * FROM freight_rate WHERE id=? FOR UPDATE", this::mapRate, id)).stream().findFirst();
    }
    public int retire(UUID id) { return jdbc.update("UPDATE freight_rate SET active=false WHERE id=?", id); }

    private FreightRate mapRate(ResultSet rs, int row) throws SQLException {
        return new FreightRate(rs.getObject("id", UUID.class), rs.getBoolean("active"), new RateDraft(
            rs.getString("carrier"), rs.getString("origin"), rs.getString("destination"),
            Equipment.valueOf(rs.getString("equipment")), rs.getObject("valid_from", LocalDate.class),
            rs.getObject("valid_to", LocalDate.class), rs.getInt("transit_days"), rs.getBigDecimal("base_amount"),
            Currency.valueOf(rs.getString("currency")), List.of(), rs.getString("external_reference")));
    }
    // Deliberately simple bounded list query for the MVP; replace with batch loading when needed.
    private List<FreightRate> hydrate(List<FreightRate> rates) {
        return rates.stream().map(rate -> {
            var d = rate.draft();
            var charges = jdbc.query("SELECT * FROM rate_charge WHERE rate_id=? ORDER BY position", (rs, row) ->
                new ChargeDraft(rs.getString("code"), rs.getBigDecimal("amount"), Currency.valueOf(rs.getString("currency")),
                    ChargeBasis.valueOf(rs.getString("basis"))), rate.id());
            return new FreightRate(rate.id(), rate.active(), new RateDraft(d.carrier(), d.origin(), d.destination(),
                d.equipment(), d.validFrom(), d.validTo(), d.transitDays(), d.baseAmount(), d.currency(), charges, d.externalReference()));
        }).toList();
    }
}
