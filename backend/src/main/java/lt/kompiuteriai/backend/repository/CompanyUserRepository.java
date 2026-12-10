package lt.kompiuteriai.backend.repository;

import lt.kompiuteriai.backend.model.CompanyUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompanyUserRepository extends JpaRepository<CompanyUser, Long> {

    Optional<CompanyUser> findByUsername(String username);
}
