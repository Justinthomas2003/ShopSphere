package com.shopsphere.entity;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity @Table(name="cart_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CartItem {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @JsonIgnore @ManyToOne @JoinColumn(name="cart_id") private Cart cart;
    @ManyToOne @JoinColumn(name="product_id",nullable=false) private Product product;
    @Column(nullable=false) private Integer quantity;
}
