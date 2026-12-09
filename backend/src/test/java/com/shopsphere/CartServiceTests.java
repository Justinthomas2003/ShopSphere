package com.shopsphere;

import com.shopsphere.dto.CartItemRequest;
import com.shopsphere.entity.*;
import com.shopsphere.exception.InsufficientStockException;
import com.shopsphere.repository.*;
import com.shopsphere.service.CartService;
import org.junit.jupiter.api.*;
import org.mockito.Mockito;
import java.util.Optional;

class CartServiceTests {
    @Test
    void rejectsQuantityAboveStock(){
        CartRepository carts=Mockito.mock(CartRepository.class);
        CartItemRepository items=Mockito.mock(CartItemRepository.class);
        ProductRepository products=Mockito.mock(ProductRepository.class);
        CartService service=new CartService(carts,items,products);
        UserAccount user=UserAccount.builder().id(1L).build();
        Product product=Product.builder().id(2L).name("Test").stock(1).active(true).build();
        Cart cart=Cart.builder().user(user).build();
        cart.setItems(new java.util.ArrayList<>());
        Mockito.when(carts.findByUser(user)).thenReturn(Optional.of(cart));
        Mockito.when(products.findById(2L)).thenReturn(Optional.of(product));
        Mockito.when(carts.save(Mockito.any())).thenReturn(cart);
        Assertions.assertThrows(InsufficientStockException.class,
            ()->service.add(user,new CartItemRequest(2L,2)));
    }
}
