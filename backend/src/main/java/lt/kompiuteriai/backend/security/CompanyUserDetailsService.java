package lt.kompiuteriai.backend.security;

import java.util.List;
import lt.kompiuteriai.backend.model.CompanyRole;
import lt.kompiuteriai.backend.model.CompanyUser;
import lt.kompiuteriai.backend.repository.CompanyUserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyUserDetailsService implements UserDetailsService {

    private final CompanyUserRepository companyUserRepository;

    public CompanyUserDetailsService(CompanyUserRepository companyUserRepository) {
        this.companyUserRepository = companyUserRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        CompanyUser user =
                companyUserRepository
                        .findByUsername(username)
                        .orElseThrow(() -> new UsernameNotFoundException("Naudotojas nerastas"));

        return new CompanyPrincipal(user);
    }

    public static final class CompanyPrincipal extends User {

        private final Long companyId;
        private final CompanyRole role;

        private CompanyPrincipal(CompanyUser user) {
            super(
                    user.getUsername(),
                    user.getPasswordHash(),
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));

            this.companyId = user.getCompany().getId();
            this.role = user.getRole();
        }

        public Long getCompanyId() {
            return companyId;
        }

        public CompanyRole getRole() {
            return role;
        }
    }
}
