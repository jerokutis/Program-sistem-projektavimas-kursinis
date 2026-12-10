package lt.kompiuteriai.backend.model;

import jakarta.persistence.*;

@Entity
@Table(name = "companies")
public class Company {

    public static final int DEFAULT_POWER_RESERVE_PERCENT = 25;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "power_reserve_percent")
    private Integer powerReservePercent;

    protected Company() {}

    public Company(String name) {
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getPowerReservePercent() {
        return powerReservePercent == null ? DEFAULT_POWER_RESERVE_PERCENT : powerReservePercent;
    }

    public void setPowerReservePercent(int powerReservePercent) {
        this.powerReservePercent = powerReservePercent;
    }

    public void setName(String name) {
        this.name = name;
    }
}
