package tn.gaming.store_inventory_service.entity;

import jakarta.persistence.*;

/** Photo d'un objet. Table à part : lister le catalogue ne charge pas les photos. */
@Entity
public class StoreItemImage {

    @Id
    private Long itemId;

    @Column(nullable = false)
    private String contentType;

    @Lob
    @Column(nullable = false, length = 16_000_000)   // MEDIUMBLOB dans MySQL
    private byte[] data;

    protected StoreItemImage() { }

    public StoreItemImage(Long itemId, String contentType, byte[] data) {
        this.itemId = itemId;
        this.contentType = contentType;
        this.data = data;
    }

    public String getContentType() { return contentType; }
    public byte[] getData() { return data; }
}
