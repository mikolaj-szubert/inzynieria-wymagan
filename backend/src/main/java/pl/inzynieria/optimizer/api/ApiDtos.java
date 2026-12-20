package pl.inzynieria.optimizer.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() { }

    public record ProductRequest(@NotBlank String name, @NotBlank String barcode,
                                 @NotBlank String category, String description) { }
    public record ShopRequest(@NotBlank String name, @NotNull @DecimalMin("0.0") BigDecimal deliveryCost,
                              @NotNull @DecimalMin("0.0") BigDecimal freeDeliveryThreshold) { }
    public record OfferRequest(@NotNull Long productId, @NotNull Long shopId,
                               @NotNull @DecimalMin("0.0") BigDecimal price) { }
    public record ProductView(Long id, String name, String barcode, String category, String description) { }
    public record ShopView(Long id, String name, BigDecimal deliveryCost, BigDecimal freeDeliveryThreshold) { }
    public record OfferView(Long id, Long productId, Long shopId, BigDecimal price) { }
    public record CartItem(@NotNull Long productId, @Min(1) int quantity) { }
    public record OptimizationRequest(@NotNull List<CartItem> items, String email) { }
    public record AssignedItem(Long productId, String name, int quantity, BigDecimal unitPrice,
                               BigDecimal lineTotal) { }
    public record ShopPlan(Long shopId, String shopName, List<AssignedItem> items,
                           BigDecimal productsTotal, BigDecimal deliveryCost) { }
    public record OptimizationResult(List<ShopPlan> shops, BigDecimal productsTotal,
                                     BigDecimal deliveryTotal, BigDecimal total,
                                     long calculationTimeMs, boolean emailSent) { }
}