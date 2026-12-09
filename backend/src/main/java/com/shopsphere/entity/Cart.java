package com.shopsphere.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name="carts")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Cart {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @OneToOne @JoinColumn(name="user_id",unique=true)
    private UserAccount user;
    @OneToMany(mappedBy="cart",cascade=CascadeType.ALL,orphanRemoval=true)
    @Builder.Default private List<CartItem> items=new ArrayList<>();
}
