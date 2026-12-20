package pl.inzynieria.optimizer.repository;

import pl.inzynieria.optimizer.model.Shop;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShopRepository extends JpaRepository<Shop, Long> { }