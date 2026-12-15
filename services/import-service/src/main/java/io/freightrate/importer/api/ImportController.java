package io.freightrate.importer.api;

import io.freightrate.importer.application.ImportService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController @RequestMapping("/api/imports")
public class ImportController {
    private final ImportService service;
    public ImportController(ImportService service) { this.service=service; }
    @PostMapping(value="/csv",consumes="multipart/form-data") public Preview csv(@RequestParam("file") MultipartFile file) { return service.csv(file); }
    @GetMapping("/carrier") public Preview carrier() { return service.carrier(); }
    @PostMapping("/ai") public Preview ai(@Valid @RequestBody TextRequest request) { return service.ai(request.text()); }
    public record TextRequest(@NotBlank @Size(max=12000) String text) {}
}
