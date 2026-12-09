package com.shopsphere.controller;

import com.shopsphere.entity.*;
import com.shopsphere.exception.*;
import com.shopsphere.repository.*;
import com.shopsphere.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping({"/api/v1/payments","/api/payments"}) @RequiredArgsConstructor
public class PaymentController {
    private final PaymentRepository payments;
    private final OrderRepository orders;
    private final UserRepository users;
    private final PaymentService paymentService;

    public record PaymentRequest(@NotNull @Positive Long orderId,
                                 @NotBlank @Pattern(regexp="(?i)COD|UPI|CARD") String method,
                                 @NotBlank @Pattern(regexp="(?i)SUCCESS|FAIL") String result){}
    @PostMapping
    public ResponseEntity<Payment> process(Authentication authentication,@Valid @RequestBody PaymentRequest request){
        UserAccount user=users.findByEmail(authentication.getName()).orElseThrow();
        return ResponseEntity.ok(paymentService.process(user,request.orderId(),request.method(),request.result()));
    }
    @GetMapping("/{id}")
    public Payment get(Authentication authentication,@PathVariable Long id){
        Payment payment=payments.findById(id).orElseThrow(()->new ResourceNotFoundException("Payment not found"));
        UserAccount user=users.findByEmail(authentication.getName()).orElseThrow();
        if(!payment.getOrder().getUser().getId().equals(user.getId()))throw new UnauthorizedOperationException("Payment does not belong to this user");
        return payment;
    }
}
