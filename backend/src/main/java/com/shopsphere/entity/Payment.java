package com.shopsphere.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity @Table(name="payments",uniqueConstraints=@UniqueConstraint(columnNames="order_id"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @JsonIgnore @OneToOne(optional=false) @JoinColumn(name="order_id")
    private Order order;
    @Column(nullable=false,precision=12,scale=2)
    private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    private PaymentStatus status;
    @Column(nullable=false,unique=true)
    private String transactionReference;
    @Column(nullable=false)
    private Instant createdAt;
    @PrePersist void onCreate(){createdAt=Instant.now(); if(status==null)status=PaymentStatus.PENDING;
        if(transactionReference==null)transactionReference="SIM-"+UUID.randomUUID();}
}
