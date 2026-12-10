package lt.kompiuteriai.backend.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lt.kompiuteriai.backend.model.AssemblyOrder;
import lt.kompiuteriai.backend.model.AssemblyOrderStatus;
import lt.kompiuteriai.backend.model.BuildSelection;
import lt.kompiuteriai.backend.service.AssemblyOrderService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/companies/{companyId}")
public class AssemblyOrderController {

    private final AssemblyOrderService orderService;

    public AssemblyOrderController(AssemblyOrderService orderService) {
        this.orderService = orderService;
    }

    public record CreateOrderRequest(
            @NotBlank @Size(max = 100) String customerName,
            @NotBlank @Email @Size(max = 254) String customerEmail,
            @Valid @NotNull BuildSelection build) {}

    public record DecideOrderRequest(@NotNull AssemblyOrderStatus status) {}

    public record OrderReceipt(
            Long id, UUID reference, BigDecimal totalPrice, AssemblyOrderStatus status) {}

    public record OrderPartResponse(String category, String name, BigDecimal price) {}

    public record OrderDetails(
            Long id,
            UUID reference,
            String customerName,
            String customerEmail,
            BigDecimal totalPrice,
            BigDecimal budget,
            Instant createdAt,
            Instant completedAt,
            AssemblyOrderStatus status,
            List<OrderPartResponse> parts) {}

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderReceipt createOrder(
            @PathVariable("companyId") Long companyId,
            @Valid @RequestBody CreateOrderRequest request) {
        AssemblyOrder order =
                orderService.createOrder(
                        companyId,
                        request.customerName(),
                        request.customerEmail(),
                        request.build());
        return toReceipt(order);
    }

    @GetMapping("/orders/{reference}")
    public OrderReceipt getOrderStatus(
            @PathVariable("companyId") Long companyId, @PathVariable("reference") UUID reference) {
        return toReceipt(orderService.getOrderStatus(companyId, reference));
    }

    @GetMapping("/management/orders")
    public List<OrderDetails> getOrders(
            @PathVariable("companyId") Long companyId,
            @RequestParam(name = "completed", defaultValue = "false") boolean completed,
            @RequestParam(name = "history", defaultValue = "false") boolean history) {
        List<AssemblyOrder> orders;

        if (history) {
            orders = orderService.getOrderHistory(companyId);
        } else if (completed) {
            orders = orderService.getCompletedOrders(companyId);
        } else {
            orders = orderService.getOrders(companyId);
        }

        return orders.stream().map(this::toDetails).toList();
    }

    @PutMapping("/management/orders/{orderId}/status")
    public OrderReceipt decideOrder(
            @PathVariable("companyId") Long companyId,
            @PathVariable("orderId") Long orderId,
            @Valid @RequestBody DecideOrderRequest request) {
        return toReceipt(orderService.decideOrder(companyId, orderId, request.status()));
    }

    @PutMapping("/management/orders/{orderId}/complete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void completeOrder(
            @PathVariable("companyId") Long companyId, @PathVariable("orderId") Long orderId) {
        orderService.completeOrder(companyId, orderId);
    }

    private OrderReceipt toReceipt(AssemblyOrder order) {
        return new OrderReceipt(
                order.getId(), order.getReference(), order.getTotalPrice(), order.getStatus());
    }

    private OrderDetails toDetails(AssemblyOrder order) {
        List<OrderPartResponse> parts =
                order.getParts().stream()
                        .map(
                                part ->
                                        new OrderPartResponse(
                                                part.getCategory(),
                                                part.getName(),
                                                part.getPrice()))
                        .toList();
        return new OrderDetails(
                order.getId(),
                order.getReference(),
                order.getCustomerName(),
                order.getCustomerEmail(),
                order.getTotalPrice(),
                order.getBudget(),
                order.getCreatedAt(),
                order.getCompletedAt(),
                order.getStatus(),
                parts);
    }
}
