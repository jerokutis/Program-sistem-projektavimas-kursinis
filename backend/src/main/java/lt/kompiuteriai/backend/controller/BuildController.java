package lt.kompiuteriai.backend.controller;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import lt.kompiuteriai.backend.model.BuildSelection;
import lt.kompiuteriai.backend.model.ComputerBuild;
import lt.kompiuteriai.backend.service.BuildEvaluationService;
import lt.kompiuteriai.backend.service.BuildService;
import lt.kompiuteriai.backend.service.CompanyService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/companies/{companyId}/builds")
public class BuildController {

    private final BuildService buildService;
    private final BuildEvaluationService buildEvaluationService;
    private final CompanyService companyService;

    public BuildController(
            BuildService buildService,
            BuildEvaluationService buildEvaluationService,
            CompanyService companyService) {
        this.buildService = buildService;
        this.buildEvaluationService = buildEvaluationService;
        this.companyService = companyService;
    }

    public record BuildEvaluationResponse(
            BigDecimal totalPrice,
            BigDecimal budget,
            boolean withinBudget,
            BigDecimal budgetExcess,
            List<String> compatibilityIssues) {}

    @PostMapping("/evaluate")
    public BuildEvaluationResponse evaluateBuild(
            @PathVariable("companyId") Long companyId, @Valid @RequestBody BuildSelection request) {
        ComputerBuild build = buildService.getBuild(companyId, request);

        BigDecimal totalPrice = buildEvaluationService.calculateTotalPrice(build);
        boolean withinBudget = buildEvaluationService.isWithinBudget(totalPrice, request.budget());
        BigDecimal budgetExcess =
                buildEvaluationService.calculateBudgetExcess(totalPrice, request.budget());
        int powerReservePercent = companyService.getPowerReservePercent(companyId);
        List<String> compatibilityIssues =
                buildEvaluationService.findCompatibilityIssues(build, powerReservePercent);

        return new BuildEvaluationResponse(
                totalPrice, request.budget(), withinBudget, budgetExcess, compatibilityIssues);
    }
}
