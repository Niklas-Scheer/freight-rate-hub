package io.freightrate.importer.application;

import io.freightrate.contracts.*;
import io.freightrate.importer.api.Preview;
import io.freightrate.importer.integration.ExternalClients;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Service
public class ImportService {
    private final CsvRateReader csv;
    private final ExternalClients external;
    private final Validator validator;
    public ImportService(CsvRateReader csv,ExternalClients external,Validator validator) { this.csv=csv; this.external=external; this.validator=validator; }
    public Preview csv(MultipartFile file) {
        if (file.isEmpty()) throw new IllegalArgumentException("Upload a non-empty CSV file");
        try (var reader=new InputStreamReader(file.getInputStream(),StandardCharsets.UTF_8)) {
            return new Preview("CSV",csv.read(reader).stream().map(this::validate).toList());
        } catch (IOException | UncheckedIOException ex) { throw new IllegalArgumentException("Invalid or unreadable CSV",ex); }
    }
    public Preview carrier() { return preview("Carrier API",external.carrierRates(),"carrier:"); }
    public Preview ai(String text) { return preview("AI draft — verify every field against the source",external.extract(text),"ai:"+digest(text)+":"); }
    private Preview preview(String source,RateDraft[] drafts,String prefix) {
        var rows=new ArrayList<Preview.Row>();
        for (int n=0;n<drafts.length;n++) {
            var d=drafts[n];
            if (d!=null) d=new RateDraft(d.carrier(),d.origin(),d.destination(),d.equipment(),d.validFrom(),d.validTo(),d.transitDays(),d.baseAmount(),d.currency(),d.charges(),
                prefix.startsWith("ai:") ? prefix+(n+1) : (d.externalReference()==null || d.externalReference().isBlank() ? null : prefix+d.externalReference()));
            rows.add(validate(new Preview.Row(n+1,d,List.of())));
        }
        return new Preview(source,rows);
    }
    private Preview.Row validate(Preview.Row row) {
        if (row.draft()==null) return new Preview.Row(row.row(),null,row.errors().isEmpty()?List.of("Missing rate"):row.errors());
        var errors=new ArrayList<>(row.errors());
        validator.validate(row.draft()).forEach(v -> errors.add(v.getPropertyPath()+": "+v.getMessage()));
        errors.addAll(RateRules.violations(row.draft()));
        if (row.draft().externalReference()==null) errors.add("Missing external reference");
        errors.sort(String::compareTo);
        return new Preview.Row(row.row(),row.draft(),List.copyOf(errors));
    }
    private static String digest(String text) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
}
