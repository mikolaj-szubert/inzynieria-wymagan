package pl.inzynieria.optimizer.service;

import pl.inzynieria.optimizer.model.Offer;
import pl.inzynieria.optimizer.model.Product;
import pl.inzynieria.optimizer.model.Shop;
import pl.inzynieria.optimizer.repository.OfferRepository;
import pl.inzynieria.optimizer.repository.ProductRepository;
import pl.inzynieria.optimizer.repository.ShopRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class DemoDataSeeder implements CommandLineRunner {
    private final ProductRepository productRepository;
    private final ShopRepository shopRepository;
    private final OfferRepository offerRepository;

    public DemoDataSeeder(ProductRepository productRepository, ShopRepository shopRepository,
                          OfferRepository offerRepository) {
        this.productRepository = productRepository;
        this.shopRepository = shopRepository;
        this.offerRepository = offerRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        List<SeedProduct> seedProducts = seedProducts();
        List<SeedShop> seedShops = seedShops();
        Map<String, Product> productsByBarcode = new HashMap<>();
        productRepository.findAll().forEach(product -> productsByBarcode.put(product.getBarcode(), product));

        List<Product> missingProducts = seedProducts.stream()
                .filter(seed -> !productsByBarcode.containsKey(seed.barcode()))
                .map(seed -> new Product(seed.name(), seed.barcode(), seed.category(), seed.description()))
                .toList();
        productRepository.saveAll(missingProducts);
        productRepository.findAll().forEach(product -> productsByBarcode.put(product.getBarcode(), product));

        Map<String, Shop> shopsByName = new HashMap<>();
        shopRepository.findAll().forEach(shop -> shopsByName.put(shop.getName(), shop));
        List<Shop> missingShops = seedShops.stream()
                .filter(seed -> !shopsByName.containsKey(seed.name()))
                .map(seed -> new Shop(seed.name(), seed.deliveryCost(), seed.freeDeliveryThreshold()))
                .toList();
        shopRepository.saveAll(missingShops);
        shopRepository.findAll().forEach(shop -> shopsByName.put(shop.getName(), shop));

        Set<String> existingOffers = new HashSet<>();
        offerRepository.findAll().forEach(offer -> existingOffers.add(offerKey(offer.getProduct(), offer.getShop())));
        List<Offer> missingOffers = new ArrayList<>();
        for (SeedProduct seed : seedProducts) {
            Product product = productsByBarcode.get(seed.barcode());
            for (int shopIndex = 0; shopIndex < seedShops.size(); shopIndex++) {
                Shop shop = shopsByName.get(seedShops.get(shopIndex).name());
                if (existingOffers.add(offerKey(product, shop))) {
                    missingOffers.add(new Offer(product, shop, seed.basePrice().add(priceAdjustment(shopIndex))));
                }
            }
        }
        offerRepository.saveAll(missingOffers);
    }

    private List<SeedShop> seedShops() {
        return List.of(
                new SeedShop("Market Alfa", new BigDecimal("8.99"), new BigDecimal("100.00")),
                new SeedShop("Market Beta", new BigDecimal("6.99"), new BigDecimal("80.00")),
                new SeedShop("Market Gamma", new BigDecimal("10.00"), new BigDecimal("120.00")),
                new SeedShop("Market Delta", new BigDecimal("5.99"), new BigDecimal("70.00")),
                new SeedShop("Market Epsilon", new BigDecimal("7.49"), new BigDecimal("90.00"))
        );
    }

    private List<SeedProduct> seedProducts() {
        return List.of(
                new SeedProduct("Mleko 2% 1 l", "5901234123457", "Nabiał", "Mleko UHT 2% tłuszczu", "3.49"),
                new SeedProduct("Chleb pszenny 500 g", "5901234123464", "Pieczywo", "Chleb krojony", "4.99"),
                new SeedProduct("Jajka 10 szt.", "5901234123471", "Nabiał", "Jaja ściółkowe, rozmiar M", "9.99"),
                new SeedProduct("Makaron spaghetti 500 g", "5901234123488", "Produkty suche", "Makaron z pszenicy durum", "5.49"),
                new SeedProduct("Kawa mielona 250 g", "5901234123495", "Napoje", "Kawa palona i mielona", "18.99"),
                new SeedProduct("Pomidory krojone 400 g", "5901234123501", "Konserwy", "Pomidory w soku własnym", "4.49"),
                new SeedProduct("Masło ekstra 200 g", "5901234123518", "Nabiał", "Masło 82% tłuszczu", "7.49"),
                new SeedProduct("Ser gouda 150 g", "5901234123525", "Nabiał", "Ser żółty w plastrach", "6.29"),
                new SeedProduct("Jogurt naturalny 180 g", "5901234123532", "Nabiał", "Jogurt naturalny bez cukru", "2.19"),
                new SeedProduct("Śmietana 18% 200 g", "5901234123549", "Nabiał", "Śmietana do zup i sosów", "3.29"),
                new SeedProduct("Ryż biały 1 kg", "5901234123556", "Produkty suche", "Ryż długoziarnisty", "6.99"),
                new SeedProduct("Kasza gryczana 400 g", "5901234123563", "Produkty suche", "Kasza prażona", "5.79"),
                new SeedProduct("Płatki owsiane 500 g", "5901234123570", "Produkty suche", "Płatki górskie", "4.39"),
                new SeedProduct("Olej rzepakowy 1 l", "5901234123587", "Produkty suche", "Olej rafinowany", "8.49"),
                new SeedProduct("Cukier biały 1 kg", "5901234123594", "Produkty suche", "Cukier kryształ", "4.29"),
                new SeedProduct("Mąka pszenna 1 kg", "5901234123600", "Produkty suche", "Mąka typ 500", "3.79"),
                new SeedProduct("Herbata czarna 20 torebek", "5901234123617", "Napoje", "Herbata ekspresowa", "6.49"),
                new SeedProduct("Sok pomarańczowy 1 l", "5901234123624", "Napoje", "Sok 100%", "7.99"),
                new SeedProduct("Woda mineralna 1,5 l", "5901234123631", "Napoje", "Woda niegazowana", "2.49"),
                new SeedProduct("Cola 1,5 l", "5901234123648", "Napoje", "Napój gazowany", "6.49"),
                new SeedProduct("Tuńczyk w sosie własnym 170 g", "5901234123655", "Konserwy", "Tuńczyk w puszce", "8.99"),
                new SeedProduct("Kukurydza konserwowa 340 g", "5901234123662", "Konserwy", "Kukurydza słodka", "4.19"),
                new SeedProduct("Fasola czerwona 400 g", "5901234123679", "Konserwy", "Fasola w zalewie", "4.49"),
                new SeedProduct("Groszek konserwowy 400 g", "5901234123686", "Konserwy", "Groszek zielony", "3.99"),
                new SeedProduct("Pierś z kurczaka 500 g", "5901234123709", "Mięso", "Filet świeży", "16.99"),
                new SeedProduct("Szynka konserwowa 200 g", "5901234123716", "Wędliny", "Szynka w plastrach", "8.49"),
                new SeedProduct("Jabłka 1 kg", "5901234123723", "Owoce i warzywa", "Jabłka deserowe", "4.99"),
                new SeedProduct("Banany 1 kg", "5901234123730", "Owoce i warzywa", "Banany świeże", "6.49"),
                new SeedProduct("Marchew 1 kg", "5901234123747", "Owoce i warzywa", "Marchew myta", "3.49"),
                new SeedProduct("Ziemniaki 2 kg", "5901234123754", "Owoce i warzywa", "Ziemniaki jadalne", "5.99")
        );
    }

    private BigDecimal priceAdjustment(int shopIndex) {
        return switch (shopIndex) {
            case 1 -> new BigDecimal("-0.20");
            case 2 -> new BigDecimal("0.15");
            case 3 -> new BigDecimal("0.05");
            case 4 -> new BigDecimal("-0.10");
            default -> BigDecimal.ZERO;
        };
    }

    private String offerKey(Product product, Shop shop) {
        return product.getId() + ":" + shop.getId();
    }

    private record SeedProduct(String name, String barcode, String category, String description, BigDecimal basePrice) {
        private SeedProduct(String name, String barcode, String category, String description, String basePrice) {
            this(name, barcode, category, description, new BigDecimal(basePrice));
        }
    }

    private record SeedShop(String name, BigDecimal deliveryCost, BigDecimal freeDeliveryThreshold) { }
}