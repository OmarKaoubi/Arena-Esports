package tn.gaming.store_inventory_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.gaming.store_inventory_service.entity.ItemType;
import tn.gaming.store_inventory_service.entity.StoreItem;

import java.util.List;

public interface StoreItemRepository extends JpaRepository<StoreItem, Long> {
    List<StoreItem> findByType(ItemType type);

    boolean existsByGameIdNotNull();
}
