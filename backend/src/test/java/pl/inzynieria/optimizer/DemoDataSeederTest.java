package pl.inzynieria.optimizer;

import pl.inzynieria.optimizer.model.Offer;
import pl.inzynieria.optimizer.model.Product;
import pl.inzynieria.optimizer.model.Shop;
import pl.inzynieria.optimizer.repository.OfferRepository;
import pl.inzynieria.optimizer.repository.ProductRepository;
import pl.inzynieria.optimizer.repository.ShopRepository;
import pl.inzynieria.optimizer.service.DemoDataSeeder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:demo-seeder-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class DemoDataSeederTest {
    @Autowired private DemoDataSeeder seeder;
    @Autowired private ProductRepository products;
    @Autowired private ShopRepository shops;
    @Autowired private OfferRepository offers;

    @BeforeEach
    void cleanDatabase() {
        offers.deleteAll();
        products.deleteAll();
        shops.deleteAll();
    }

    @Test
    void addsMissingDemoDataWithoutOverwritingExistingRecordsOrCreatingDuplicates() {
        Product existingProduct = products.save(new Product("Mój produkt", "5901234123457", "Moja kategoria", ""));
        Shop existingShop = shops.save(new Shop("Market Alfa", new BigDecimal("1.00"), new BigDecimal("10.00")));
        offers.save(new Offer(existingProduct, existingShop, new BigDecimal("1.23")));

        seeder.run();

        assertThat(products.count()).isEqualTo(30);
        assertThat(shops.count()).isEqualTo(5);
        assertThat(offers.count()).isEqualTo(150);
        assertThat(products.findByBarcode("5901234123457").orElseThrow().getName()).isEqualTo("Mój produkt");
        assertThat(offers.findByProductId(existingProduct.getId()))
                .filteredOn(offer -> offer.getShop().getId().equals(existingShop.getId()))
                .singleElement()
                .extracting(Offer::getPrice)
                .isEqualTo(new BigDecimal("1.23"));

        seeder.run();

        assertThat(products.count()).isEqualTo(30);
        assertThat(shops.count()).isEqualTo(5);
        assertThat(offers.count()).isEqualTo(150);
    }
}