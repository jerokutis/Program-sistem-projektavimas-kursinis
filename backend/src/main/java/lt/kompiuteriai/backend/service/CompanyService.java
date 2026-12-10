package lt.kompiuteriai.backend.service;

import java.util.List;
import lt.kompiuteriai.backend.model.Company;
import lt.kompiuteriai.backend.repository.CompanyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CompanyService {

    private CompanyRepository companyRepository;

    public CompanyService(CompanyRepository companyRepository) {
        this.companyRepository = companyRepository;
    }

    public Company createCompany(String name) {
        Company company = new Company(name);

        return companyRepository.save(company);
    }

    public List<Company> getCompanies() {
        return companyRepository.findAll();
    }

    @Transactional(readOnly = true)
    public int getPowerReservePercent(Long companyId) {
        return findCompany(companyId).getPowerReservePercent();
    }

    @Transactional
    public int updatePowerReservePercent(Long companyId, int powerReservePercent) {
        Company company = findCompany(companyId);
        company.setPowerReservePercent(powerReservePercent);
        return company.getPowerReservePercent();
    }

    private Company findCompany(Long companyId) {
        return companyRepository
                .findById(companyId)
                .orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Įmonė nerasta"));
    }
}
