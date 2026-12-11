package tn.gaming.store_inventory_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.gaming.store_inventory_service.entity.InventoryItem;

import java.util.List;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {
    List<InventoryItem> findByPlayerId(Long playerId);
    boolean existsByPlayerIdAndStoreItemId(Long playerId, Long storeItemId);
}