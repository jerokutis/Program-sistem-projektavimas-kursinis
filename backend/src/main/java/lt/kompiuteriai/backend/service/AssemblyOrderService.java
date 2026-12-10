package lt.kompiuteriai.backend.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lt.kompiuteriai.backend.model.AssemblyOrder;
import lt.kompiuteriai.backend.model.AssemblyOrderStatus;
import lt.kompiuteriai.backend.model.BuildSelection;
import lt.kompiuteriai.backend.model.Company;
import lt.kompiuteriai.backend.model.ComputerBuild;
import lt.kompiuteriai.backend.model.ComputerComponent;
import lt.kompiuteriai.backend.repository.AssemblyOrderRepository;
import lt.kompiuteriai.backend.repository.CompanyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AssemblyOrderService {

    private final AssemblyOrderRepository orderRepository;
    private final CompanyRepository companyRepository;
    private final BuildService buildService;
    private final BuildEvaluationService buildEvaluationService;

    public AssemblyOrderService(
            AssemblyOrderRepository orderRepository,
            CompanyRepository companyRepository,
            BuildService buildService,
            BuildEvaluationService buildEvaluationService) {
        this.orderRepository = orderRepository;
        this.companyRepository = companyRepository;
        this.buildService = buildService;
        this.buildEvaluationService = buildEvaluationService;
    }

    @Transactional
    public AssemblyOrder createOrder(
            Long companyId, String customerName, String customerEmail, BuildSelection selection) {
        Company company =
                companyRepository
                        .findById(companyId)
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Įmonė nerasta."));
        ComputerBuild build = buildService.getBuild(companyId, selection);
        List<String> issues =
                buildEvaluationService.findCompatibilityIssues(
                        build, company.getPowerReservePercent());
        if (!issues.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Komplektacija nesuderinama. " + String.join(" ", issues));
        }

        BigDecimal totalPrice = buildEvaluationService.calculateTotalPrice(build);
        List<AssemblyOrder.Part> parts =
                List.of(
                        copyPart("Procesorius", build.processor()),
                        copyPart("Pagrindinė plokštė", build.motherboard()),
                        copyPart("RAM", build.memory()),
                        copyPart("Vaizdo plokštė", build.graphicsCard()),
                        copyPart("SSD diskas", build.storage()),
                        copyPart("Maitinimo blokas", build.powerSupply()),
                        copyPart("Aušintuvas", build.cooler()),
                        copyPart("Korpusas", build.computerCase()));

        return orderRepository.save(
                new AssemblyOrder(
                        company,
                        customerName.strip(),
                        customerEmail.strip(),
                        totalPrice,
                        selection.budget(),
                        parts));
    }

    @Transactional(readOnly = true)
    public List<AssemblyOrder> getOrders(Long companyId) {
        return orderRepository.findActiveByCompanyId(companyId, AssemblyOrderStatus.REJECTED);
    }

    @Transactional(readOnly = true)
    public List<AssemblyOrder> getCompletedOrders(Long companyId) {
        return orderRepository.findCompletedByCompanyId(companyId);
    }

    @Transactional(readOnly = true)
    public List<AssemblyOrder> getOrderHistory(Long companyId) {
        return orderRepository.findHistoryByCompanyId(companyId, AssemblyOrderStatus.REJECTED);
    }

    @Transactional(readOnly = true)
    public AssemblyOrder getOrderStatus(Long companyId, UUID reference) {
        return orderRepository
                .findByCompany_IdAndReference(companyId, reference)
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Užsakymas nerastas."));
    }

    @Transactional
    public AssemblyOrder decideOrder(Long companyId, Long orderId, AssemblyOrderStatus status) {
        if (status != AssemblyOrderStatus.APPROVED && status != AssemblyOrderStatus.REJECTED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Užsakymą galima patvirtinti arba atmesti.");
        }

        AssemblyOrder order = findOrderForUpdate(companyId, orderId);
        if (order.getStatus() != AssemblyOrderStatus.NEW) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Dėl šio užsakymo jau priimtas sprendimas.");
        }

        order.setStatus(status);
        return order;
    }

    @Transactional
    public void completeOrder(Long companyId, Long orderId) {
        AssemblyOrder order = findOrderForUpdate(companyId, orderId);
        if (order.getStatus() != AssemblyOrderStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Surinktu galima pažymėti tik priimtą užsakymą.");
        }

        if (order.getCompletedAt() == null) {
            order.complete();
        }
    }

    private AssemblyOrder findOrderForUpdate(Long companyId, Long orderId) {
        return orderRepository
                .findByCompany_IdAndId(companyId, orderId)
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Šios įmonės užsakymas nerastas."));
    }

    private AssemblyOrder.Part copyPart(String category, ComputerComponent component) {
        return new AssemblyOrder.Part(category, component.getName(), component.getPrice());
    }
}
