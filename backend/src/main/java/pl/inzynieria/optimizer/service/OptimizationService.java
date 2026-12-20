package pl.inzynieria.optimizer.service;

import pl.inzynieria.optimizer.api.ApiDtos;
import pl.inzynieria.optimizer.model.Offer;
import pl.inzynieria.optimizer.model.Shop;
import pl.inzynieria.optimizer.repository.OfferRepository;
import pl.inzynieria.optimizer.repository.ProductRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OptimizationService {
    private final OfferRepository offerRepository;
    private final ProductRepository productRepository;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final long emailThresholdSeconds;

    public OptimizationService(OfferRepository offerRepository, ProductRepository productRepository,
                               ObjectProvider<JavaMailSender> mailSenderProvider,
                               @Value("${optimization.email.threshold-seconds:5}") long emailThresholdSeconds) {
        this.offerRepository = offerRepository;
        this.productRepository = productRepository;
        this.mailSenderProvider = mailSenderProvider;
        this.emailThresholdSeconds = emailThresholdSeconds;
    }

    @Transactional(readOnly = true)
    public ApiDtos.OptimizationResult optimize(ApiDtos.OptimizationRequest request) {
        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Koszyk nie może być pusty");
        }
        long start = System.nanoTime();
        List<Line> lines = request.items().stream().map(item -> {
            var product = productRepository.findById(item.productId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie znaleziono produktu"));
            List<Offer> offers = offerRepository.findByProductId(item.productId()).stream()
                    .sorted(Comparator.comparing(Offer::getPrice)).toList();
            if (offers.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Brak ofert dla produktu: " + product.getName());
            }
            return new Line(product.getId(), product.getName(), item.quantity(), offers);
        }).sorted(Comparator.comparingInt((Line line) -> line.offers().size()).thenComparing(Line::name)).toList();

        Search search = new Search(lines);
        search.visit(0, new LinkedHashMap<>(), BigDecimal.ZERO);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        if (search.bestAssignment == null) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Nie można zrealizować koszyka");
        }

        Map<Long, List<ApiDtos.AssignedItem>> itemsByShop = new LinkedHashMap<>();
        Map<Long, BigDecimal> totalsByShop = new LinkedHashMap<>();
        Map<Long, Shop> shops = new LinkedHashMap<>();
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            Offer offer = search.bestAssignment.get(i);
            BigDecimal lineTotal = offer.getPrice().multiply(BigDecimal.valueOf(line.quantity()));
            itemsByShop.computeIfAbsent(offer.getShop().getId(), ignored -> new ArrayList<>())
                    .add(new ApiDtos.AssignedItem(line.productId(), line.name(), line.quantity(),
                            offer.getPrice(), lineTotal));
            totalsByShop.merge(offer.getShop().getId(), lineTotal, BigDecimal::add);
            shops.put(offer.getShop().getId(), offer.getShop());
        }
        List<ApiDtos.ShopPlan> plans = new ArrayList<>();
        BigDecimal productTotal = BigDecimal.ZERO;
        BigDecimal deliveryTotal = BigDecimal.ZERO;
        for (Long shopId : itemsByShop.keySet()) {
            Shop shop = shops.get(shopId);
            BigDecimal subtotal = totalsByShop.get(shopId);
            BigDecimal delivery = subtotal.compareTo(shop.getFreeDeliveryThreshold()) >= 0
                    ? BigDecimal.ZERO : shop.getDeliveryCost();
            productTotal = productTotal.add(subtotal);
            deliveryTotal = deliveryTotal.add(delivery);
            plans.add(new ApiDtos.ShopPlan(shopId, shop.getName(), itemsByShop.get(shopId), subtotal, delivery));
        }
        boolean emailSent = sendEmailIfNeeded(request.email(), plans, productTotal, deliveryTotal, elapsedMs);
        return new ApiDtos.OptimizationResult(plans, productTotal, deliveryTotal,
                productTotal.add(deliveryTotal), elapsedMs, emailSent);
    }

    private boolean sendEmailIfNeeded(String email, List<ApiDtos.ShopPlan> plans,
                                      BigDecimal products, BigDecimal delivery, long elapsedMs) {
        if (email == null || email.isBlank() || elapsedMs < emailThresholdSeconds * 1_000) return false;
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) return false;
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("Wynik optymalizacji zakupów");
        String details = plans.stream().map(plan -> plan.shopName() + ": " + plan.productsTotal()
                + " zł, dostawa " + plan.deliveryCost() + " zł").reduce((a, b) -> a + "\n" + b).orElse("");
        message.setText("Optymalny koszt koszyka: " + products.add(delivery) + " zł\n\n" + details);
        try {
            sender.send(message);
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private record Line(Long productId, String name, int quantity, List<Offer> offers) { }

    private static class Search {
        private final List<Line> lines;
        private final BigDecimal[] minimumRemaining;
        private BigDecimal bestCost;
        private Map<Integer, Offer> bestAssignment;

        private Search(List<Line> lines) {
            this.lines = lines;
            this.minimumRemaining = new BigDecimal[lines.size() + 1];
            minimumRemaining[lines.size()] = BigDecimal.ZERO;
            for (int i = lines.size() - 1; i >= 0; i--) {
                Line line = lines.get(i);
                BigDecimal cheapest = line.offers().get(0).getPrice()
                        .multiply(BigDecimal.valueOf(line.quantity()));
                minimumRemaining[i] = minimumRemaining[i + 1].add(cheapest);
            }
        }

        private void visit(int index, Map<Long, Bucket> buckets, BigDecimal itemTotal) {
            if (bestCost != null && itemTotal.add(minimumRemaining[index]).compareTo(bestCost) >= 0) return;
            if (index == lines.size()) {
                BigDecimal total = itemTotal;
                for (Bucket bucket : buckets.values()) {
                    if (bucket.subtotal.compareTo(bucket.shop.getFreeDeliveryThreshold()) < 0) {
                        total = total.add(bucket.shop.getDeliveryCost());
                    }
                }
                if (bestCost == null || total.compareTo(bestCost) < 0) {
                    bestCost = total;
                    bestAssignment = new HashMap<>(currentAssignment);
                }
                return;
            }
            Line line = lines.get(index);
            for (Offer offer : line.offers()) {
                BigDecimal lineTotal = offer.getPrice().multiply(BigDecimal.valueOf(line.quantity()));
                Long shopId = offer.getShop().getId();
                Bucket existing = buckets.get(shopId);
                boolean created = existing == null;
                if (created) {
                    existing = new Bucket(offer.getShop());
                    buckets.put(shopId, existing);
                }
                existing.subtotal = existing.subtotal.add(lineTotal);
                currentAssignment.put(index, offer);
                visit(index + 1, buckets, itemTotal.add(lineTotal));
                currentAssignment.remove(index);
                existing.subtotal = existing.subtotal.subtract(lineTotal);
                if (created) buckets.remove(shopId);
            }
        }

        private final Map<Integer, Offer> currentAssignment = new HashMap<>();
    }

    private static class Bucket {
        private final Shop shop;
        private BigDecimal subtotal = BigDecimal.ZERO;
        private Bucket(Shop shop) { this.shop = shop; }
    }
}