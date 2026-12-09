package com.shopsphere.dto;
import java.math.BigDecimal;

public record CartItemResponse(Long id,Long productId,String name,BigDecimal price,String imageUrl,Integer quantity){}
