package pl.inzynieria.optimizer.api;

import jakarta.validation.Valid;
import pl.inzynieria.optimizer.api.ApiDtos.*;
import pl.inzynieria.optimizer.model.Offer;
import pl.inzynieria.optimizer.model.Product;
import pl.inzynieria.optimizer.model.Shop;
import pl.inzynieria.optimizer.repository.OfferRepository;
import pl.inzynieria.optimizer.repository.ProductRepository;
import pl.inzynieria.optimizer.repository.ShopRepository;
import pl.inzynieria.optimizer.service.OptimizationService;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:5173")
@Transactional
public class CatalogController {
    private final ProductRepository products;
    private final ShopRepository shops;
    private final OfferRepository offers;
    private final OptimizationService optimizationService;

    public CatalogController(ProductRepository products, ShopRepository shops,
                             OfferRepository offers, OptimizationService optimizationService) {
        this.products = products;
        this.shops = shops;
        this.offers = offers;
        this.optimizationService = optimizationService;
    }

    @GetMapping("/products")
    public List<ProductView> products() {
        return products.findAll().stream().map(this::view).toList();
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductView createProduct(@Valid @RequestBody ProductRequest request) {
        return view(products.save(new Product(request.name(), request.barcode(), request.category(), request.description())));
    }

    @PutMapping("/products/{id}")
    public ProductView updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        Product product = products.findById(id).orElseThrow(() -> missing("Nie znaleziono produktu"));
        product.update(request.name(), request.barcode(), request.category(), request.description());
        return view(products.save(product));
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@PathVariable Long id) {
        products.delete(products.findById(id).orElseThrow(() -> missing("Nie znaleziono produktu")));
    }

    @GetMapping("/categories")
    public List<String> categories() {
        return products.findAll().stream().map(Product::getCategory).distinct().sorted().toList();
    }

    @GetMapping("/shops")
    public List<ShopView> shops() { return shops.findAll().stream().map(this::view).toList(); }

    @PostMapping("/shops")
    @ResponseStatus(HttpStatus.CREATED)
    public ShopView createShop(@Valid @RequestBody ShopRequest request) {
        return view(shops.save(new Shop(request.name(), request.deliveryCost(), request.freeDeliveryThreshold())));
    }

    @PutMapping("/shops/{id}")
    public ShopView updateShop(@PathVariable Long id, @Valid @RequestBody ShopRequest request) {
        Shop shop = shops.findById(id).orElseThrow(() -> missing("Nie znaleziono sklepu"));
        shop.update(request.name(), request.deliveryCost(), request.freeDeliveryThreshold());
        return view(shops.save(shop));
    }

    @DeleteMapping("/shops/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteShop(@PathVariable Long id) {
        shops.delete(shops.findById(id).orElseThrow(() -> missing("Nie znaleziono sklepu")));
    }

    @GetMapping("/offers")
    public List<OfferView> offers() { return offers.findAll().stream().map(this::view).toList(); }

    @PostMapping("/offers")
    @ResponseStatus(HttpStatus.CREATED)
    public OfferView createOffer(@Valid @RequestBody OfferRequest request) {
        Product product = products.findById(request.productId()).orElseThrow(() -> missing("Nie znaleziono produktu"));
        Shop shop = shops.findById(request.shopId()).orElseThrow(() -> missing("Nie znaleziono sklepu"));
        return view(offers.save(new Offer(product, shop, request.price())));
    }

    @PutMapping("/offers/{id}")
    public OfferView updateOffer(@PathVariable Long id, @Valid @RequestBody OfferRequest request) {
        Offer offer = offers.findById(id).orElseThrow(() -> missing("Nie znaleziono oferty"));
        Product product = products.findById(request.productId()).orElseThrow(() -> missing("Nie znaleziono produktu"));
        Shop shop = shops.findById(request.shopId()).orElseThrow(() -> missing("Nie znaleziono sklepu"));
        offer.update(product, shop, request.price());
        return view(offers.save(offer));
    }

    @DeleteMapping("/offers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOffer(@PathVariable Long id) {
        offers.delete(offers.findById(id).orElseThrow(() -> missing("Nie znaleziono oferty")));
    }

    @PostMapping("/optimize")
    public OptimizationResult optimize(@Valid @RequestBody OptimizationRequest request) {
        return optimizationService.optimize(request);
    }

    private ProductView view(Product product) {
        return new ProductView(product.getId(), product.getName(), product.getBarcode(), product.getCategory(), product.getDescription());
    }

    private ShopView view(Shop shop) {
        return new ShopView(shop.getId(), shop.getName(), shop.getDeliveryCost(), shop.getFreeDeliveryThreshold());
    }

    private OfferView view(Offer offer) {
        return new OfferView(offer.getId(), offer.getProduct().getId(), offer.getShop().getId(), offer.getPrice());
    }

    private ResponseStatusException missing(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}