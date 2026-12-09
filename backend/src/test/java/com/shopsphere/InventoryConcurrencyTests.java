package com.shopsphere;

import com.shopsphere.entity.*;
import com.shopsphere.repository.*;
import com.shopsphere.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class InventoryConcurrencyTests {
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired CategoryRepository categories;
    @Autowired BrandRepository brands;
    @Autowired CartRepository carts;
    @Autowired CartItemRepository cartItems;
    @Autowired OrderRepository orders;
    @Autowired OrderService orderService;

    @Test
    void simultaneousOrdersForLastUnitDoNotOversell() throws Exception {
        String suffix=Long.toString(System.nanoTime());
        UserAccount first=user("race-a-"+suffix+"@example.com");
        UserAccount second=user("race-b-"+suffix+"@example.com");
        Category category=categories.saveAndFlush(Category.builder().name("Race category "+suffix).slug("race-"+suffix).build());
        Brand brand=brands.saveAndFlush(Brand.builder().name("Race brand "+suffix).build());
        Product product=products.saveAndFlush(Product.builder().name("Concurrency stock "+suffix)
            .price(BigDecimal.TEN).stock(1).active(true).imageUrl("https://example.test/concurrency-stock.png")
            .category(category).brand(brand).build());
        addToCart(first,product);
        addToCart(second,product);

        CountDownLatch ready=new CountDownLatch(2);
        CountDownLatch start=new CountDownLatch(1);
        ExecutorService executor=Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> a=executor.submit(()->place(first,ready,start));
            Future<Boolean> b=executor.submit(()->place(second,ready,start));
            assertTrue(ready.await(5,TimeUnit.SECONDS));
            start.countDown();
            int successful=(a.get(15,TimeUnit.SECONDS)?1:0)+(b.get(15,TimeUnit.SECONDS)?1:0);
            assertEquals(1,successful);
            assertEquals(0,products.findById(product.getId()).orElseThrow().getStock());
            assertEquals(1,orders.findByUser(first).size()+orders.findByUser(second).size());
        } finally {
            executor.shutdownNow();
        }
    }

    private boolean place(UserAccount user,CountDownLatch ready,CountDownLatch start) {
        ready.countDown();
        try {
            if(!start.await(5,TimeUnit.SECONDS))return false;
            orderService.placeOrder(user,"UPI");
            return true;
        } catch(RuntimeException | InterruptedException e) {
            if(e instanceof InterruptedException)Thread.currentThread().interrupt();
            return false;
        }
    }
    private UserAccount user(String email) {
        return users.saveAndFlush(UserAccount.builder().name("Race test")
            .email(email).password("unused").active(true).roles(Set.of("ROLE_USER")).build());
    }
    private void addToCart(UserAccount user,Product product) {
        Cart cart=carts.saveAndFlush(Cart.builder().user(user).items(new ArrayList<>()).build());
        CartItem item=cartItems.saveAndFlush(CartItem.builder().cart(cart).product(product).quantity(1).build());
        cart.getItems().add(item);
        carts.saveAndFlush(cart);
    }
}
