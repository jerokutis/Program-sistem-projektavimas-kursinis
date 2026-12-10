package lt.kompiuteriai.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lt.kompiuteriai.backend.model.AssemblyOrder;
import lt.kompiuteriai.backend.model.BuildSelection;
import lt.kompiuteriai.backend.model.Company;
import lt.kompiuteriai.backend.model.CompanyRole;
import lt.kompiuteriai.backend.model.CompanyUser;
import lt.kompiuteriai.backend.model.ComputerCase;
import lt.kompiuteriai.backend.model.ComputerComponent;
import lt.kompiuteriai.backend.model.Cooler;
import lt.kompiuteriai.backend.model.GraphicsCard;
import lt.kompiuteriai.backend.model.Memory;
import lt.kompiuteriai.backend.model.Motherboard;
import lt.kompiuteriai.backend.model.PowerSupply;
import lt.kompiuteriai.backend.model.Processor;
import lt.kompiuteriai.backend.model.Storage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AssemblyOrderIntegrationTest {

    private static final String PASSWORD = "assembly-test-password";
    private static final String APPROVE = "{\"status\":\"APPROVED\"}";
    private static final String REJECT = "{\"status\":\"REJECTED\"}";

    @Autowired private EntityManager entityManager;
    @Autowired private MockMvc mockMvc;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AssemblyOrderService orderService;

    @Test
    void buyerCanOrderAndOnlyTheOwnerAdminCanDecide() throws Exception {
        Company owner = company("Surinkimo įmonė", 25);
        Company other = company("Kita surinkimo įmonė", 25);
        account(owner, "order-employee", CompanyRole.EMPLOYEE);
        account(owner, "order-admin", CompanyRole.ADMIN);
        account(other, "order-other-admin", CompanyRole.ADMIN);
        BuildSelection selection = buildFor(owner);

        mockMvc.perform(
                        post("/api/companies/{companyId}/orders", owner.getId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(orderBody(selection)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPrice").value(900))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.reference").isString());

        entityManager.flush();
        entityManager.clear();

        AssemblyOrder order = orderService.getOrders(owner.getId()).getFirst();
        assertEquals(8, order.getParts().size());
        assertEquals("Vaizdo plokštė", order.getParts().get(3).getName());
        String trackingPath = "/api/companies/{companyId}/orders/{reference}";
        mockMvc.perform(get(trackingPath, owner.getId(), order.getReference()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.customerEmail").doesNotExist())
                .andExpect(jsonPath("$.customerName").doesNotExist());
        mockMvc.perform(get(trackingPath, other.getId(), order.getReference()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(trackingPath, owner.getId(), UUID.randomUUID()))
                .andExpect(status().isNotFound());

        String ownList = "/api/companies/" + owner.getId() + "/management/orders";
        String statusPath = ownList + "/" + order.getId() + "/status";

        mockMvc.perform(get(ownList).with(httpBasic("order-employee", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerEmail").value("pirkejas@example.test"))
                .andExpect(jsonPath("$[0].parts.length()").value(8));

        mockMvc.perform(
                        put(statusPath)
                                .with(httpBasic("order-employee", PASSWORD))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(ownList).with(httpBasic("order-other-admin", PASSWORD)))
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        put(statusPath)
                                .with(httpBasic("order-other-admin", PASSWORD))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE))
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        put(
                                        "/api/companies/{companyId}/management/orders/{orderId}/status",
                                        other.getId(),
                                        order.getId())
                                .with(httpBasic("order-other-admin", PASSWORD))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE))
                .andExpect(status().isNotFound());

        GraphicsCard card = entityManager.find(GraphicsCard.class, selection.graphicsCardId());
        card.setPrice(new BigDecimal("300.00"));
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(
                        put(statusPath)
                                .with(httpBasic("order-admin", PASSWORD))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.totalPrice").value(900));

        mockMvc.perform(get(trackingPath, owner.getId(), order.getReference()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(
                        put(statusPath)
                                .with(httpBasic("order-admin", PASSWORD))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(REJECT))
                .andExpect(status().isConflict());

        mockMvc.perform(get(ownList).with(httpBasic("order-employee", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("APPROVED"))
                .andExpect(jsonPath("$[0].parts[3].price").value(250));
    }

    @Test
    void rejectedOrdersMoveFromActiveListToHistory() throws Exception {
        Company owner = company("Atmetimo įmonė", 25);
        account(owner, "order-reject-admin", CompanyRole.ADMIN);
        AssemblyOrder order =
                orderService.createOrder(
                        owner.getId(), "Pirkėjas", "pirkejas@example.test", buildFor(owner));

        mockMvc.perform(
                        put(
                                        "/api/companies/{companyId}/management/orders/{orderId}/status",
                                        owner.getId(),
                                        order.getId())
                                .with(httpBasic("order-reject-admin", PASSWORD))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(REJECT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        String listPath = "/api/companies/" + owner.getId() + "/management/orders";
        mockMvc.perform(get(listPath).with(httpBasic("order-reject-admin", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(
                        get(listPath)
                                .param("history", "true")
                                .with(httpBasic("order-reject-admin", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(order.getId().intValue()))
                .andExpect(jsonPath("$[0].status").value("REJECTED"));

        mockMvc.perform(
                        get(listPath)
                                .param("completed", "true")
                                .with(httpBasic("order-reject-admin", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void rejectsOrderThatDoesNotMeetCompanyPowerReserve() throws Exception {
        Company owner = company("Didesnio rezervo įmonė", 40);
        BuildSelection selection = buildFor(owner);

        mockMvc.perform(
                        post("/api/companies/{companyId}/orders", owner.getId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(orderBody(selection)))
                .andExpect(status().isConflict());

        assertEquals(0, orderService.getOrders(owner.getId()).size());
    }

    @Test
    void onlyOwnerAdminCanCompleteAnAcceptedOrderAndItLeavesActiveList() throws Exception {
        Company owner = company("Surinkimo patikros įmonė", 25);
        Company other = company("Kita surinkimo patikros įmonė", 25);
        account(owner, "complete-admin", CompanyRole.ADMIN);
        account(other, "complete-other-admin", CompanyRole.ADMIN);
        account(owner, "complete-employee", CompanyRole.EMPLOYEE);
        AssemblyOrder order =
                orderService.createOrder(
                        owner.getId(), "Pirkėjas", "pirkejas@example.test", buildFor(owner));
        Long orderId = order.getId();
        String listPath = "/api/companies/" + owner.getId() + "/management/orders";
        String orderPath = listPath + "/" + orderId;

        mockMvc.perform(put(orderPath + "/complete").with(httpBasic("complete-admin", PASSWORD)))
                .andExpect(status().isConflict());

        mockMvc.perform(
                        put(orderPath + "/status")
                                .with(httpBasic("complete-admin", PASSWORD))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(APPROVE))
                .andExpect(status().isOk());

        mockMvc.perform(put(orderPath + "/complete").with(httpBasic("complete-employee", PASSWORD)))
                .andExpect(status().isForbidden());

        mockMvc.perform(put(orderPath + "/complete").with(httpBasic("complete-admin", PASSWORD)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(listPath).with(httpBasic("complete-employee", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(
                        get(listPath)
                                .param("completed", "true")
                                .with(httpBasic("complete-employee", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(orderId.intValue()))
                .andExpect(jsonPath("$[0].completedAt").isString())
                .andExpect(jsonPath("$[0].parts.length()").value(8));

        mockMvc.perform(
                        get(listPath)
                                .param("completed", "true")
                                .with(httpBasic("complete-other-admin", PASSWORD)))
                .andExpect(status().isForbidden());

        mockMvc.perform(
                        get(listPath)
                                .param("history", "true")
                                .with(httpBasic("complete-employee", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(orderId.intValue()))
                .andExpect(jsonPath("$[0].completedAt").isString());

        assertEquals(0, orderService.getOrders(owner.getId()).size());
        entityManager.flush();
        entityManager.clear();
        AssemblyOrder finished = entityManager.find(AssemblyOrder.class, orderId);
        assertNotNull(finished.getCompletedAt());

        mockMvc.perform(put(orderPath + "/complete").with(httpBasic("complete-admin", PASSWORD)))
                .andExpect(status().isNoContent());
        entityManager.flush();
        entityManager.clear();
        assertEquals(
                finished.getCompletedAt(),
                entityManager.find(AssemblyOrder.class, orderId).getCompletedAt());
    }

    @Test
    void deletingOtherCatalogCategoriesRequiresOwnerAdminAndPreservesOrderedParts()
            throws Exception {
        Company owner = company("Katalogo savininkė", 25);
        Company other = company("Kita katalogo įmonė", 25);
        account(owner, "catalog-admin", CompanyRole.ADMIN);
        account(owner, "catalog-employee", CompanyRole.EMPLOYEE);
        account(other, "catalog-other-admin", CompanyRole.ADMIN);
        BuildSelection selection = buildFor(owner);
        AssemblyOrder order =
                orderService.createOrder(
                        owner.getId(), "Pirkėjas", "pirkejas@example.test", selection);
        Long motherboardId = selection.motherboardId();
        String path = "/api/companies/{companyId}/management/motherboards/{productId}";

        mockMvc.perform(
                        delete(path, owner.getId(), motherboardId)
                                .with(httpBasic("catalog-employee", PASSWORD)))
                .andExpect(status().isForbidden());
        mockMvc.perform(
                        delete(path, other.getId(), motherboardId)
                                .with(httpBasic("catalog-other-admin", PASSWORD)))
                .andExpect(status().isNotFound());

        mockMvc.perform(
                        delete(path, owner.getId(), motherboardId)
                                .with(httpBasic("catalog-admin", PASSWORD)))
                .andExpect(status().isNoContent());
        entityManager.flush();
        entityManager.clear();

        assertNull(entityManager.find(Motherboard.class, motherboardId));
        AssemblyOrder stored = entityManager.find(AssemblyOrder.class, order.getId());
        assertEquals("Plokštė", stored.getParts().get(1).getName());
    }

    private Company company(String name, int powerReservePercent) {
        Company company = new Company(name);
        company.setPowerReservePercent(powerReservePercent);
        entityManager.persist(company);
        return company;
    }

    private void account(Company company, String username, CompanyRole role) {
        entityManager.persist(
                new CompanyUser(username, passwordEncoder.encode(PASSWORD), role, company));
    }

    private BuildSelection buildFor(Company owner) {
        Processor cpu = new Processor("Procesorius", new BigDecimal("200.00"), "AM5");
        cpu.setPowerConsumptionW(100);
        Motherboard board = new Motherboard("Plokštė", new BigDecimal("150.00"), "AM5", "DDR5");
        board.setSupportedStorageTypes(Set.of("M2_2280_PCIE"));
        Memory memory = new Memory("RAM", new BigDecimal("90.00"), "DDR5", 32);
        GraphicsCard gpu = new GraphicsCard("Vaizdo plokštė", new BigDecimal("250.00"), 300);
        gpu.setPowerConsumptionW(170);
        Storage storage = new Storage("SSD", new BigDecimal("60.00"), "M2_2280_PCIE", 1000);
        PowerSupply powerSupply = new PowerSupply("Maitinimo blokas", new BigDecimal("70.00"), 500);
        Cooler cooler = new Cooler("Aušintuvas", new BigDecimal("30.00"), Set.of("AM5"), 155);
        ComputerCase computerCase = new ComputerCase("Korpusas", new BigDecimal("50.00"), 320);
        computerCase.setMaxCoolerHeightMm(160);

        for (ComputerComponent component :
                List.of(cpu, board, memory, gpu, storage, powerSupply, cooler, computerCase)) {
            component.setCompany(owner);
            entityManager.persist(component);
        }
        entityManager.flush();

        return new BuildSelection(
                cpu.getId(),
                board.getId(),
                memory.getId(),
                gpu.getId(),
                storage.getId(),
                powerSupply.getId(),
                cooler.getId(),
                computerCase.getId(),
                new BigDecimal("1000.00"));
    }

    private String orderBody(BuildSelection selection) {
        return """
                {
                    "customerName": "Pirkėjas",
                    "customerEmail": "pirkejas@example.test",
                    "build": {
                        "processorId": %d,
                        "motherboardId": %d,
                        "memoryId": %d,
                        "graphicsCardId": %d,
                        "storageId": %d,
                        "powerSupplyId": %d,
                        "coolerId": %d,
                        "caseId": %d,
                        "budget": 1000
                    }
                }
                """
                .formatted(
                        selection.processorId(),
                        selection.motherboardId(),
                        selection.memoryId(),
                        selection.graphicsCardId(),
                        selection.storageId(),
                        selection.powerSupplyId(),
                        selection.coolerId(),
                        selection.caseId());
    }
}
