package com.shopsphere.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;

@Entity @Table(name="order_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OrderItem {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @JsonIgnore @ManyToOne(optional=false) @JoinColumn(name="order_id")
    private Order order;
    @ManyToOne(optional=false) @JoinColumn(name="product_id")
    private Product product;
    @Column(nullable=false) private Integer quantity;
    @Column(nullable=false) private String productName;
    @Column(nullable=false,precision=12,scale=2)
    private BigDecimal unitPrice;
}
