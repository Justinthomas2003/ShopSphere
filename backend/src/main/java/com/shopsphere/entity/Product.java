package com.shopsphere.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;

@Entity @Table(name="products")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank @Column(nullable=false) private String name;
    @Column(length=4000) private String description;
    @NotNull @DecimalMin("0.01") @Column(nullable=false,precision=12,scale=2) private BigDecimal price;
    @Column(precision=12,scale=2) private BigDecimal originalPrice;
    private String imageUrl;
    @NotNull @Min(0) @Column(nullable=false) private Integer stock;
    private Double rating;
    private Integer reviewCount;
    private boolean active = true;
    @JsonIgnore @Version
    private Long version;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="category_id")
    private Category category;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="brand_id")
    private Brand brand;

    @JsonIgnore
    @AssertTrue(message="Active products require a category, brand, and image URL")
    public boolean isActiveCatalogComplete() {
        return !active || category != null && brand != null && imageUrl != null && !imageUrl.isBlank();
    }

    @JsonIgnore
    @AssertTrue(message="Original price cannot be lower than sale price")
    public boolean isOriginalPriceValid() {
        return originalPrice == null || price == null || originalPrice.compareTo(price) >= 0;
    }
}
