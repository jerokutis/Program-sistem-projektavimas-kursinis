package lt.kompiuteriai.backend.model;

import jakarta.persistence.*;

@Entity
@Table(name = "company_users")
public class CompanyUser {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, unique = true, length = 100)
    private String username;
    
    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CompanyRole role;
    
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    protected CompanyUser() {}

    public CompanyUser(String username, String passwordHash, CompanyRole role, Company company) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.company = company;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public CompanyRole getRole() {
        return role;
    }

    public Company getCompany() {
        return company;
    }
}
