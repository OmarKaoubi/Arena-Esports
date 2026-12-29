package tn.gaming.store_inventory_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.gaming.store_inventory_service.entity.StoreItemImage;

public interface StoreItemImageRepository extends JpaRepository<StoreItemImage, Long> {
}
