package io.freightrate.rate.api;

import io.freightrate.rate.application.QuoteService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.UUID;

@RestController @RequestMapping("/api/quotes")
public class QuoteController {
    private final QuoteService service;
    public QuoteController(QuoteService service) { this.service=service; }
    @PostMapping("/compare") public ComparisonResponse compare(@Valid @RequestBody QuoteRequest request) { return service.compare(request); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public QuoteResponse create(@Valid @RequestBody CreateQuoteRequest request) { return service.create(request); }
    @GetMapping("/{id}") public QuoteResponse find(@PathVariable UUID id) { return service.find(id); }
}
