package com.shopsphere.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity @Table(name="inventory_transactions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class InventoryTransaction {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional=false) @JoinColumn(name="product_id")
    private Product product;
    @Column(nullable=false) private Integer quantityChange;
    @Column(nullable=false) private String reason;
    @Column(nullable=false) private Instant createdAt;
    @PrePersist void onCreate(){createdAt=Instant.now();}
}
