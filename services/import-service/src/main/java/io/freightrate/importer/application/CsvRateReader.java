package io.freightrate.importer.application;

import io.freightrate.contracts.*;
import io.freightrate.contracts.Currency;
import io.freightrate.importer.api.Preview;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;
import java.io.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Component
public class CsvRateReader {
    private static final List<String> REQUIRED = List.of("reference","carrier","origin","destination","equipment",
        "valid_from","valid_to","transit_days","base_amount","currency");
    public List<Preview.Row> read(Reader reader) throws IOException {
        var result=new ArrayList<Preview.Row>();
        try (var parser=CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setTrim(true).build().parse(reader)) {
            if (!parser.getHeaderNames().containsAll(REQUIRED)) throw new IllegalArgumentException("Required CSV columns: "+String.join(", ",REQUIRED));
            for (var record:parser) {
                if (result.size() >= 200) throw new IllegalArgumentException("Maximum 200 CSV rows");
                int row=Math.toIntExact(record.getRecordNumber());
                try {
                    var currency=Currency.valueOf(record.get("currency"));
                    var charges=new ArrayList<ChargeDraft>();
                    charge(record,charges,"baf","BAF",currency,ChargeBasis.PER_CONTAINER);
                    charge(record,charges,"thc_origin","THC_ORIGIN",Currency.EUR,ChargeBasis.PER_CONTAINER);
                    charge(record,charges,"thc_destination","THC_DESTINATION",Currency.EUR,ChargeBasis.PER_CONTAINER);
                    charge(record,charges,"doc_fee","DOC",Currency.EUR,ChargeBasis.PER_SHIPMENT);
                    if (record.get("reference").isBlank()) throw new IllegalArgumentException("Missing reference");
                    var draft=new RateDraft(record.get("carrier"),record.get("origin"),record.get("destination"),
                        Equipment.valueOf(record.get("equipment")),LocalDate.parse(record.get("valid_from")),LocalDate.parse(record.get("valid_to")),
                        Integer.parseInt(record.get("transit_days")),new BigDecimal(record.get("base_amount")),currency,charges,"csv:"+record.get("reference"));
                    result.add(new Preview.Row(row,draft,List.of()));
                } catch (RuntimeException ex) { result.add(new Preview.Row(row,null,List.of("Invalid CSV data: "+ex.getMessage()))); }
            }
        }
        if (result.isEmpty()) throw new IllegalArgumentException("CSV contains no rate rows");
        return result;
    }
    private void charge(CSVRecord row,List<ChargeDraft> charges,String column,String code,Currency currency,ChargeBasis basis) {
        if (row.isMapped(column) && row.isSet(column) && !row.get(column).isBlank())
            charges.add(new ChargeDraft(code,new BigDecimal(row.get(column)),currency,basis));
    }
}
