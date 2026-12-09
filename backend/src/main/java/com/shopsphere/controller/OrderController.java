package com.shopsphere.controller;

import com.shopsphere.entity.*;
import com.shopsphere.repository.UserRepository;
import com.shopsphere.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping({"/api/v1/orders","/api/orders"}) @RequiredArgsConstructor
public class OrderController {
    private final OrderService orders;
    private final UserRepository users;

    public record PlaceOrderRequest(String paymentMethod){}
    public record StatusRequest(OrderStatus status){}

    @PostMapping
    public Order place(Authentication authentication,@RequestBody(required=false) PlaceOrderRequest request){
        return orders.placeOrder(user(authentication),request==null?null:request.paymentMethod());
    }
    @GetMapping
    public List<Order> all(Authentication authentication){return orders.customerOrders(user(authentication));}
    @GetMapping("/{id}")
    public Order get(Authentication authentication,@PathVariable Long id){
        return orders.customerOrder(user(authentication),id);
    }
    @PutMapping("/{id}/status")
    public Order status(Authentication authentication,@PathVariable Long id,@RequestBody StatusRequest request){
        return orders.updateStatus(id,request.status());
    }
    @PostMapping("/{id}/cancel")
    public Order cancel(Authentication authentication,@PathVariable Long id){
        return orders.cancel(user(authentication),id);
    }
    private UserAccount user(Authentication authentication){return users.findByEmail(authentication.getName()).orElseThrow();}
}
