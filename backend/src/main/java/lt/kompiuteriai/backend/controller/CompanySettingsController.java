package lt.kompiuteriai.backend.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lt.kompiuteriai.backend.service.CompanyService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/companies/{companyId}/management/settings")
public class CompanySettingsController {

    private final CompanyService companyService;

    public CompanySettingsController(CompanyService companyService) {
        this.companyService = companyService;
    }

    public record PowerReserveRequest(
            @NotNull @Min(0) @Max(100) @Digits(integer = 3, fraction = 0)
                    BigDecimal powerReservePercent) {}

    public record PowerReserveResponse(int powerReservePercent) {}

    @GetMapping
    public PowerReserveResponse getSettings(@PathVariable("companyId") Long companyId) {
        return new PowerReserveResponse(companyService.getPowerReservePercent(companyId));
    }

    @PutMapping
    public PowerReserveResponse updateSettings(
            @PathVariable("companyId") Long companyId,
            @Valid @RequestBody PowerReserveRequest request) {
        int updated =
                companyService.updatePowerReservePercent(
                        companyId, request.powerReservePercent().intValueExact());
        return new PowerReserveResponse(updated);
    }
}
