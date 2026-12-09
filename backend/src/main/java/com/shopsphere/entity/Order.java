package com.shopsphere.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name="orders")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Order {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional=false) @JoinColumn(name="user_id")
    private UserAccount user;
    @Column(nullable=false,precision=12,scale=2)
    private BigDecimal total;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    private OrderStatus status;
    @Builder.Default @OneToMany(mappedBy="order",cascade=CascadeType.ALL,orphanRemoval=true)
    private List<OrderItem> items=new ArrayList<>();
    @OneToOne(mappedBy="order",cascade=CascadeType.ALL)
    private Payment payment;
    @Column(nullable=false,updatable=false)
    private Instant createdAt;
    @PrePersist
    void onCreate(){createdAt=Instant.now(); if(status==null)status=OrderStatus.PENDING;}
}
