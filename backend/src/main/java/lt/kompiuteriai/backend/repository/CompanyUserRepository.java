package lt.kompiuteriai.backend.repository;

import java.util.Optional;
import lt.kompiuteriai.backend.model.CompanyUser;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyUserRepository extends JpaRepository<CompanyUser, Long> {

    Optional<CompanyUser> findByUsername(String username);
}
