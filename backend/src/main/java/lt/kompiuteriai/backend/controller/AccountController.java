package lt.kompiuteriai.backend.controller;

import lt.kompiuteriai.backend.model.CompanyRole;
import lt.kompiuteriai.backend.security.CompanyUserDetailsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AccountController {

    @GetMapping("/api/auth/me")
    public AccountResponse getAccount(
            @AuthenticationPrincipal CompanyUserDetailsService.CompanyPrincipal user) {
        return new AccountResponse(user.getUsername(), user.getCompanyId(), user.getRole());
    }

    public record AccountResponse(String username, Long companyId, CompanyRole role) {}
}
