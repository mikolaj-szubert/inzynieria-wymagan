package pl.inzynieria.optimizer.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = "barcode"))
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String barcode;
    @Column(nullable = false)
    private String category;
    private String description;

    protected Product() { }

    public Product(String name, String barcode, String category, String description) {
        this.name = name;
        this.barcode = barcode;
        this.category = category;
        this.description = description;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getBarcode() { return barcode; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public void update(String name, String barcode, String category, String description) {
        this.name = name;
        this.barcode = barcode;
        this.category = category;
        this.description = description;
    }
}