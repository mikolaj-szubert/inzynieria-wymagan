package pl.inzynieria.optimizer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.inzynieria.optimizer.model.Offer;
import pl.inzynieria.optimizer.model.Product;
import pl.inzynieria.optimizer.model.Shop;
import pl.inzynieria.optimizer.repository.OfferRepository;
import pl.inzynieria.optimizer.repository.ProductRepository;
import pl.inzynieria.optimizer.repository.ShopRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:optimizer-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class OptimizationApiTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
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
    void selectsSlightlyMoreExpensiveItemsWhenTheyAvoidDeliveryFees() throws Exception {
        Product coffee = products.save(new Product("Kawa", "10001", "Napoje", ""));
        Product tea = products.save(new Product("Herbata", "10002", "Napoje", ""));
        Shop marketA = shops.save(new Shop("Sklep A", new BigDecimal("5.00"), new BigDecimal("8.00")));
        Shop marketB = shops.save(new Shop("Sklep B", new BigDecimal("5.00"), new BigDecimal("8.00")));
        offers.save(new Offer(coffee, marketA, new BigDecimal("1.00")));
        offers.save(new Offer(coffee, marketB, new BigDecimal("7.00")));
        offers.save(new Offer(tea, marketA, new BigDecimal("8.00")));
        offers.save(new Offer(tea, marketB, new BigDecimal("1.00")));

        String response = mockMvc.perform(post("/api/optimize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"items":[{"productId":%d,"quantity":1},{"productId":%d,"quantity":1}]}
                                """.formatted(coffee.getId(), tea.getId())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode result = objectMapper.readTree(response);
        assertThat(result.get("total").decimalValue()).isEqualByComparingTo("8.00");
        assertThat(result.get("deliveryTotal").decimalValue()).isEqualByComparingTo("0.00");
        assertThat(result.get("shops")).hasSize(1);
        assertThat(result.get("shops").get(0).get("shopName").asText()).isEqualTo("Sklep B");
    }

    @Test
    void returnsUnprocessableEntityWhenProductHasNoStoreOffer() throws Exception {
        Product product = products.save(new Product("Sok", "10003", "Napoje", ""));

        mockMvc.perform(post("/api/optimize")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(("{\"items\":[{\"productId\":%d,\"quantity\":1}]}").formatted(product.getId())))
                .andExpect(status().isUnprocessableEntity());
    }
}