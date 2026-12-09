package com.shopsphere;

import com.shopsphere.entity.*;
import com.shopsphere.exception.InsufficientStockException;
import com.shopsphere.repository.*;
import com.shopsphere.service.OrderService;
import org.junit.jupiter.api.*;
import org.mockito.Mockito;
import java.util.ArrayList;
import java.util.Optional;

class OrderServiceTests {
    @Test
    void rejectsInsufficientStockDuringOrder(){
        CartRepository carts=Mockito.mock(CartRepository.class);
        OrderRepository orders=Mockito.mock(OrderRepository.class);
        CartItemRepository items=Mockito.mock(CartItemRepository.class);
        InventoryTransactionRepository inventory=Mockito.mock(InventoryTransactionRepository.class);
        PaymentRepository payments=Mockito.mock(PaymentRepository.class);
        OrderService service=new OrderService(carts,orders,items,inventory,payments);
        UserAccount user=UserAccount.builder().id(1L).build();
        Product product=Product.builder().id(2L).name("Test").stock(0).active(true).build();
        Cart cart=Cart.builder().user(user).items(new ArrayList<>()).build();
        cart.getItems().add(CartItem.builder().cart(cart).product(product).quantity(1).build());
        Mockito.when(carts.findByUser(user)).thenReturn(Optional.of(cart));
        Assertions.assertThrows(InsufficientStockException.class,()->service.placeOrder(user,"UPI"));
    }
}
