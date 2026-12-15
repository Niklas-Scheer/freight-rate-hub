package io.freightrate.importer.api;

import io.freightrate.contracts.RateDraft;
import java.util.List;
public record Preview(String source, List<Row> rows) {
    public record Row(int row, RateDraft draft, List<String> errors) {}
}
