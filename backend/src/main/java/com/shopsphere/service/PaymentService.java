package com.shopsphere.service;

import com.shopsphere.entity.*;
import com.shopsphere.exception.*;
import com.shopsphere.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository payments;

    @Transactional
    public Payment process(UserAccount user,Long orderId,String method,String result) {
        Payment payment=payments.findByOrderIdForUpdate(orderId)
            .orElseThrow(()->new ResourceNotFoundException("Payment not found"));
        if(!payment.getOrder().getUser().getId().equals(user.getId()))
            throw new UnauthorizedOperationException("Payment does not belong to this user");
        if(payment.getStatus()!=PaymentStatus.PENDING)
            throw new PaymentProcessingException("Payment has already been processed");
        if(!method.equalsIgnoreCase("COD") && !method.equalsIgnoreCase("UPI") && !method.equalsIgnoreCase("CARD"))
            throw new PaymentProcessingException("Unsupported simulated payment method");
        payment.setStatus(result.equalsIgnoreCase("FAIL")?PaymentStatus.FAILED:PaymentStatus.SUCCESS);
        return payments.save(payment);
    }
}
