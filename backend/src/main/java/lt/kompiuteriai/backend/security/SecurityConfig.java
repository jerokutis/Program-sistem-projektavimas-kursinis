package lt.kompiuteriai.backend.security;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import lt.kompiuteriai.backend.model.CompanyRole;
import lt.kompiuteriai.backend.security.CompanyUserDetailsService.CompanyPrincipal;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        AuthenticationEntryPoint authenticationRequired =
                (request, response, exception) ->
                        writeError(
                                response,
                                HttpServletResponse.SC_UNAUTHORIZED,
                                "Prisijunkite su galiojančia įmonės paskyra");

        http.csrf(AbstractHttpConfigurer::disable);
        http.formLogin(AbstractHttpConfigurer::disable);
        http.httpBasic(basic -> basic.authenticationEntryPoint(authenticationRequired));
        http.logout(AbstractHttpConfigurer::disable);
        http.requestCache(AbstractHttpConfigurer::disable);
        http.sessionManagement(
                session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        http.exceptionHandling(
                errors ->
                        errors.authenticationEntryPoint(authenticationRequired)
                                .accessDeniedHandler(
                                        (request, response, exception) ->
                                                writeError(
                                                        response,
                                                        HttpServletResponse.SC_FORBIDDEN,
                                                        "Neturite teisės atlikti šio veiksmo.")));

        String companyPath = "/api/companies/{companyId:[0-9]+}";
        String componentPath =
                companyPath
                        + "/{component:processors|motherboards|memories|graphics-cards|storages|power-supplies|coolers|cases}";
        String supplierCardsPath = companyPath + "/management/graphics-cards";
        String companySettingsPath = companyPath + "/management/settings";
        String supplierOrdersPath = companyPath + "/management/orders";

        AuthorizationManager<RequestAuthorizationContext> supplierRead =
                companyAccess(CompanyRole.EMPLOYEE, CompanyRole.ADMIN);
        AuthorizationManager<RequestAuthorizationContext> supplierWrite =
                companyAccess(CompanyRole.ADMIN);

        http.authorizeHttpRequests(
                authorize ->
                        authorize
                                .requestMatchers(HttpMethod.GET, "/api/companies")
                                .permitAll()
                                .requestMatchers(HttpMethod.GET, "/api/auth/me")
                                .hasAnyRole("EMPLOYEE", "ADMIN")
                                .requestMatchers(
                                        HttpMethod.GET,
                                        componentPath,
                                        componentPath + "/compatible",
                                        companyPath + "/motherboards/compatible-by-memory",
                                        companyPath + "/orders/{reference}")
                                .permitAll()
                                .requestMatchers(
                                        HttpMethod.POST,
                                        companyPath + "/builds/evaluate",
                                        companyPath + "/orders")
                                .permitAll()
                                .requestMatchers(
                                        HttpMethod.GET,
                                        supplierCardsPath,
                                        companySettingsPath,
                                        supplierOrdersPath)
                                .access(supplierRead)
                                .requestMatchers(
                                        HttpMethod.PUT,
                                        companySettingsPath,
                                        supplierOrdersPath + "/{orderId:[0-9]+}/status",
                                        supplierOrdersPath + "/{orderId:[0-9]+}/complete")
                                .access(supplierWrite)
                                .requestMatchers(HttpMethod.POST, componentPath)
                                .access(supplierWrite)
                                .requestMatchers(
                                        HttpMethod.PUT,
                                        supplierCardsPath + "/{cardId:[0-9]+}/publish")
                                .access(supplierWrite)
                                .requestMatchers(
                                        HttpMethod.DELETE,
                                        companyPath + "/management/{category}/{productId:[0-9]+}")
                                .access(supplierWrite)
                                .anyRequest()
                                .denyAll());

        return http.build();
    }

    private AuthorizationManager<RequestAuthorizationContext> companyAccess(CompanyRole... roles) {
        Set<CompanyRole> allowedRoles = Set.of(roles);

        return (authentication, context) -> {
            Authentication current = authentication.get();
            if (current == null
                    || !current.isAuthenticated()
                    || !(current.getPrincipal() instanceof CompanyPrincipal account)) {
                return new AuthorizationDecision(false);
            }

            String companyId = context.getVariables().get("companyId");
            boolean ownCompany = account.getCompanyId().toString().equals(companyId);

            return new AuthorizationDecision(
                    ownCompany && allowedRoles.contains(account.getRole()));
        };
    }

    private void writeError(HttpServletResponse response, int status, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
