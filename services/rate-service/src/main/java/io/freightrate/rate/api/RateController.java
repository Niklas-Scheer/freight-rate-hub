package io.freightrate.rate.api;

import io.freightrate.contracts.RateDraft;
import io.freightrate.rate.application.RateService;
import io.freightrate.rate.domain.FreightRate;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.List;
import java.util.UUID;

@RestController @RequestMapping("/api/rates")
public class RateController {
    private final RateService service;
    public RateController(RateService service) { this.service=service; }
    @GetMapping public List<FreightRate> list() { return service.list(); }
    @PostMapping public FreightRate create(@Valid @RequestBody RateDraft draft) { return service.create(draft); }
    @PostMapping("/{id}/retire") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retire(@PathVariable UUID id) { service.retire(id); }
}
