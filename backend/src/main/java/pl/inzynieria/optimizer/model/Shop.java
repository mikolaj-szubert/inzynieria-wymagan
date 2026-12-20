package pl.inzynieria.optimizer.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;

@Entity
public class Shop {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String name;
    @DecimalMin("0.0")
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal deliveryCost;
    @DecimalMin("0.0")
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal freeDeliveryThreshold;

    protected Shop() { }

    public Shop(String name, BigDecimal deliveryCost, BigDecimal freeDeliveryThreshold) {
        this.name = name;
        this.deliveryCost = deliveryCost;
        this.freeDeliveryThreshold = freeDeliveryThreshold;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public BigDecimal getDeliveryCost() { return deliveryCost; }
    public BigDecimal getFreeDeliveryThreshold() { return freeDeliveryThreshold; }
    public void update(String name, BigDecimal deliveryCost, BigDecimal freeDeliveryThreshold) {
        this.name = name;
        this.deliveryCost = deliveryCost;
        this.freeDeliveryThreshold = freeDeliveryThreshold;
    }
}