package com.shopsphere.service;

import com.shopsphere.dto.*;
import com.shopsphere.entity.*;
import com.shopsphere.exception.*;
import com.shopsphere.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;

@Service @RequiredArgsConstructor
public class CartService {
    private final CartRepository carts;
    private final CartItemRepository cartItems;
    private final ProductRepository products;

    @Transactional
    public CartResponse getOrCreate(UserAccount user) {
        return toResponse(getCart(user));
    }
    @Transactional
    public CartResponse add(UserAccount user, CartItemRequest request) {
        Cart cart=getCart(user);
        Product product=products.findById(request.productId())
            .orElseThrow(()->new ResourceNotFoundException("Product not found"));
        if (!product.isActive()) throw new ResourceNotFoundException("Product is not available");
        if (product.getStock()==null || product.getStock()<request.quantity())
            throw new InsufficientStockException("Insufficient stock for product");
        CartItem existing=cart.getItems().stream().filter(i->i.getProduct().getId().equals(product.getId())).findFirst().orElse(null);
        if(existing!=null){
            int next=existing.getQuantity()+request.quantity();
            if(next>product.getStock())throw new InsufficientStockException("Insufficient stock for product");
            existing.setQuantity(next);
        }else{
            CartItem item=CartItem.builder().cart(cart).product(product).quantity(request.quantity()).build();
            cart.getItems().add(item);
        }
        carts.save(cart);
        return toResponse(cart);
    }
    @Transactional
    public CartResponse update(UserAccount user,Long itemId,int quantity) {
        if(quantity<1)throw new IllegalArgumentException("Quantity must be at least 1");
        Cart cart=getCart(user);
        CartItem item=cart.getItems().stream().filter(i->i.getId()!=null && i.getId().equals(itemId)).findFirst()
            .orElseThrow(()->new UnauthorizedOperationException("Cart item does not belong to this user"));
        if(item.getProduct().getStock()<quantity)throw new InsufficientStockException("Insufficient stock for product");
        item.setQuantity(quantity);
        return toResponse(cart);
    }
    @Transactional
    public void remove(UserAccount user,Long itemId) {
        Cart cart=getCart(user);
        CartItem item=cart.getItems().stream().filter(i->i.getId()!=null && i.getId().equals(itemId)).findFirst()
            .orElseThrow(()->new UnauthorizedOperationException("Cart item does not belong to this user"));
        cart.getItems().remove(item);
        item.setCart(null);
        cartItems.delete(item);
    }
    @Transactional
    public void clear(UserAccount user) {
        Cart cart=getCart(user);
        cartItems.deleteAll(cart.getItems());
        cart.getItems().clear();
    }
    public Cart getCart(UserAccount user){
        return carts.findByUser(user).orElseGet(()->carts.save(Cart.builder().user(user).items(new ArrayList<>()).build()));
    }
    public CartResponse toResponse(Cart cart){
        var items=cart.getItems().stream().map(i->new CartItemResponse(i.getId(),i.getProduct().getId(),
            i.getProduct().getName(),i.getProduct().getPrice(),i.getProduct().getImageUrl(),i.getQuantity())).toList();
        BigDecimal subtotal=cart.getItems().stream()
            .map(i->i.getProduct().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
            .reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal delivery=CartPricing.delivery(subtotal);
        return new CartResponse(items,subtotal,delivery,subtotal.add(delivery));
    }
}
