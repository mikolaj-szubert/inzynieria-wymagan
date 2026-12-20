package pl.inzynieria.optimizer.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "shop_id"}))
public class Offer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
    @ManyToOne(optional = false)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;
    private BigDecimal price;

    protected Offer() { }

    public Offer(Product product, Shop shop, BigDecimal price) {
        this.product = product;
        this.shop = shop;
        this.price = price;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public Shop getShop() { return shop; }
    public BigDecimal getPrice() { return price; }
    public void update(Product product, Shop shop, BigDecimal price) {
        this.product = product;
        this.shop = shop;
        this.price = price;
    }
}