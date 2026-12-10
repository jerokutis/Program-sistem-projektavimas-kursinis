package lt.kompiuteriai.backend.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "assembly_orders")
public class AssemblyOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private UUID reference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @Column(nullable = false, length = 100)
    private String customerName;

    @Column(nullable = false, length = 254)
    private String customerEmail;

    @Column(nullable = false, precision = 11, scale = 2)
    private BigDecimal totalPrice;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal budget;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant completedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AssemblyOrderStatus status;

    @ElementCollection
    @CollectionTable(name = "assembly_order_parts", joinColumns = @JoinColumn(name = "order_id"))
    @OrderColumn(name = "part_position")
    private List<Part> parts = new ArrayList<>();

    protected AssemblyOrder() {}

    public AssemblyOrder(
            Company company,
            String customerName,
            String customerEmail,
            BigDecimal totalPrice,
            BigDecimal budget,
            List<Part> parts) {
        this.reference = UUID.randomUUID();
        this.company = company;
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.totalPrice = totalPrice;
        this.budget = budget;
        this.parts = new ArrayList<>(parts);
        this.createdAt = Instant.now();
        this.status = AssemblyOrderStatus.NEW;
    }

    public Long getId() {
        return id;
    }

    public UUID getReference() {
        return reference;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void complete() {
        this.completedAt = Instant.now();
    }

    public AssemblyOrderStatus getStatus() {
        return status;
    }

    public List<Part> getParts() {
        return List.copyOf(parts);
    }

    public void setStatus(AssemblyOrderStatus status) {
        this.status = status;
    }

    @Embeddable
    public static class Part {

        @Column(nullable = false, length = 60)
        private String category;

        @Column(nullable = false)
        private String name;

        @Column(nullable = false, precision = 10, scale = 2)
        private BigDecimal price;

        protected Part() {}

        public Part(String category, String name, BigDecimal price) {
            this.category = category;
            this.name = name;
            this.price = price;
        }

        public String getCategory() {
            return category;
        }

        public String getName() {
            return name;
        }

        public BigDecimal getPrice() {
            return price;
        }
    }
}
