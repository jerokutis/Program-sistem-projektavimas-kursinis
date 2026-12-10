package lt.kompiuteriai.backend.security;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import lt.kompiuteriai.backend.controller.AccountController;
import lt.kompiuteriai.backend.controller.CompanySettingsController;
import lt.kompiuteriai.backend.controller.GraphicsCardController;
import lt.kompiuteriai.backend.controller.SupplierGraphicsCardController;
import lt.kompiuteriai.backend.model.Company;
import lt.kompiuteriai.backend.model.CompanyRole;
import lt.kompiuteriai.backend.model.CompanyUser;
import lt.kompiuteriai.backend.model.GraphicsCard;
import lt.kompiuteriai.backend.repository.CompanyUserRepository;
import lt.kompiuteriai.backend.service.CompanyService;
import lt.kompiuteriai.backend.service.GraphicsCardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({
        AccountController.class,
        CompanySettingsController.class,
        GraphicsCardController.class,
        SupplierGraphicsCardController.class
})
@Import({SecurityConfig.class, CompanyUserDetailsService.class})
class CompanyApiSecurityTest {

    private static final String BALTIC_CARDS = "/api/companies/1/management/graphics-cards";
    private static final String NORDIC_CARDS = "/api/companies/2/management/graphics-cards";
    private static final String TEST_PASSWORD = "security-test-password";

    @Autowired private MockMvc mockMvc;
    @Autowired private PasswordEncoder passwordEncoder;

    @MockitoBean private CompanyUserRepository companyUserRepository;
    @MockitoBean private GraphicsCardService graphicsCardService;
    @MockitoBean private CompanyService companyService;

    private static final String BALTIC_SETTINGS = "/api/companies/1/management/settings";
    private static final String NORDIC_SETTINGS = "/api/companies/2/management/settings";
    private static final String SETTINGS_BODY = "{\"powerReservePercent\":40}";

    @BeforeEach
    void prepareAccounts() {
        Company baltic = mock(Company.class);
        when(baltic.getId()).thenReturn(1L);
        String passwordHash = passwordEncoder.encode(TEST_PASSWORD);
        when(companyUserRepository.findByUsername("employee"))
                .thenReturn(
                        Optional.of(
                                new CompanyUser(
                                        "employee", passwordHash, CompanyRole.EMPLOYEE, baltic)));
        when(companyUserRepository.findByUsername("admin"))
                .thenReturn(
                        Optional.of(
                                new CompanyUser("admin", passwordHash, CompanyRole.ADMIN, baltic)));
    }

    @Test
    void allowsPublicCatalogRead() throws Exception {
        mockMvc.perform(get("/api/companies/1/graphics-cards")).andExpect(status().isOk());

        verify(graphicsCardService).getGraphicsCards(1L);
    }

    @Test
    void identifiesAuthenticatedEmployee() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(httpBasic("employee", TEST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("employee"))
                .andExpect(jsonPath("$.companyId").value(1))
                .andExpect(jsonPath("$.role").value("EMPLOYEE"));
    }

    @Test
    void rejectsWrongPassword() throws Exception {
        mockMvc.perform(get(BALTIC_CARDS).with(httpBasic("employee", "wrong-password")))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(graphicsCardService);
    }

    @Test
    void requiresAnAccountForSupplierCards() throws Exception {
        mockMvc.perform(get(BALTIC_CARDS)).andExpect(status().isUnauthorized());

        verifyNoInteractions(graphicsCardService);
    }

    @Test
    void allowsEmployeeToReadOwnDraft() throws Exception {
        GraphicsCard draft = new GraphicsCard("Baltic juodraštis", new BigDecimal("200.00"), 230);
        draft.setPublished(false);
        when(graphicsCardService.getSupplierGraphicsCards(1L)).thenReturn(List.of(draft));

        mockMvc.perform(get(BALTIC_CARDS).with(httpBasic("employee", TEST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Baltic juodraštis"))
                .andExpect(jsonPath("$[0].published").value(false));
    }

    @Test
    void rejectsReadingAnotherCompanyDrafts() throws Exception {
        mockMvc.perform(get(NORDIC_CARDS).with(httpBasic("employee", TEST_PASSWORD)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(graphicsCardService);
    }

    @Test
    void rejectsPublishingByEmployee() throws Exception {
        mockMvc.perform(put(BALTIC_CARDS + "/3/publish").with(httpBasic("employee", TEST_PASSWORD)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(graphicsCardService);
    }

    @Test
    void allowsAdminToPublishOwnCard() throws Exception {
        GraphicsCard published = new GraphicsCard("Baltic plokštė", new BigDecimal("200.00"), 230);
        when(graphicsCardService.publishGraphicsCard(1L, 3L)).thenReturn(published);

        mockMvc.perform(put(BALTIC_CARDS + "/3/publish").with(httpBasic("admin", TEST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(true));

        verify(graphicsCardService).publishGraphicsCard(1L, 3L);
    }

    @Test
    void rejectsAdminPublishingForAnotherCompany() throws Exception {
        mockMvc.perform(put(NORDIC_CARDS + "/4/publish").with(httpBasic("admin", TEST_PASSWORD)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(graphicsCardService);
    }

    @Test
    void allowsAdminToUpdateOwnPowerReserve() throws Exception {
        when(companyService.updatePowerReservePercent(1L, 40)).thenReturn(40);

        mockMvc.perform(
                        put(BALTIC_SETTINGS)
                                .with(httpBasic("admin", TEST_PASSWORD))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(SETTINGS_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.powerReservePercent").value(40));

        verify(companyService).updatePowerReservePercent(1L, 40);
    }

    @Test
    void rejectsChangingSettingsByEmployee() throws Exception {
        mockMvc.perform(
                        put(BALTIC_SETTINGS)
                                .with(httpBasic("employee", TEST_PASSWORD))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(SETTINGS_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(companyService);
    }

    @Test
    void rejectsChangingAnotherCompanySettings() throws Exception {
        mockMvc.perform(
                        put(NORDIC_SETTINGS)
                                .with(httpBasic("admin", TEST_PASSWORD))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(SETTINGS_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(companyService);
    }

    @Test
    void rejectsFractionalPowerReserve() throws Exception {
        mockMvc.perform(
                        put(BALTIC_SETTINGS)
                                .with(httpBasic("admin", TEST_PASSWORD))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"powerReservePercent\":40.5}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(companyService);
    }
}
