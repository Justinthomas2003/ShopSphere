package com.shopsphere.controller;

import com.shopsphere.dto.CartItemRequest;
import com.shopsphere.dto.CartResponse;
import com.shopsphere.entity.UserAccount;
import com.shopsphere.repository.UserRepository;
import com.shopsphere.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/v1/cart","/api/cart"})
@RequiredArgsConstructor
public class CartController {
    private final CartService cartService;
    private final UserRepository users;

    @GetMapping
    public CartResponse get(Authentication authentication){return cartService.getOrCreate(user(authentication));}
    @PostMapping("/add")
    public ResponseEntity<CartResponse> addLegacy(Authentication authentication,@Valid @RequestBody CartItemRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(cartService.add(user(authentication),request));
    }
    @PostMapping("/items")
    public ResponseEntity<CartResponse> add(Authentication authentication,@Valid @RequestBody CartItemRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(cartService.add(user(authentication),request));
    }
    @PutMapping("/items/{id}")
    public CartResponse update(Authentication authentication,@PathVariable Long id,@RequestParam int quantity){
        return cartService.update(user(authentication),id,quantity);
    }
    @DeleteMapping("/items/{id}")
    public ResponseEntity<Void> remove(Authentication authentication,@PathVariable Long id){
        cartService.remove(user(authentication),id);return ResponseEntity.noContent().build();
    }
    @DeleteMapping
    public ResponseEntity<Void> clear(Authentication authentication){
        cartService.clear(user(authentication));return ResponseEntity.noContent().build();
    }
    private UserAccount user(Authentication authentication){
        return users.findByEmail(authentication.getName()).orElseThrow();
    }
}
