package tn.gaming.store_inventory_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import tn.gaming.store_inventory_service.entity.InventoryItem;

import java.util.List;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {
    List<InventoryItem> findByPlayerId(String playerId);
    List<InventoryItem> findByPlayerIdAndEquippedTrue(String playerId);

    boolean existsByStoreItemId(Long storeItemId);

    /** 1 si la ligne vient d'être supprimée, 0 si elle l'était déjà : un objet n'est remboursé qu'une fois. */
    @Modifying
    @Query("delete from InventoryItem i where i.id = :id")
    int remove(Long id);

    boolean existsByPlayerIdAndStoreItemId(String playerId, Long storeItemId);
}