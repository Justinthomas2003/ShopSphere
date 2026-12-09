package com.shopsphere.service;

import com.shopsphere.entity.*;
import com.shopsphere.exception.*;
import com.shopsphere.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

@Service @RequiredArgsConstructor
public class OrderService {
    private final CartRepository carts;
    private final OrderRepository orders;
    private final CartItemRepository cartItems;
    private final InventoryTransactionRepository inventoryTransactions;
    private final PaymentRepository payments;

    @Transactional
    public Order placeOrder(UserAccount user,String paymentMethod) {
        Cart cart=carts.findByUser(user).orElseThrow(()->new InvalidOrderException("Cart is empty"));
        if(cart.getItems().isEmpty())throw new InvalidOrderException("Cart is empty");
        Order order=Order.builder().user(user).status(OrderStatus.PENDING).total(BigDecimal.ZERO).build();
        BigDecimal total=BigDecimal.ZERO;
        for(CartItem cartItem:cart.getItems()){
            Product product=cartItem.getProduct();
            if(!product.isActive())throw new InvalidOrderException("Product is unavailable");
            if(product.getStock()==null || product.getStock()<cartItem.getQuantity())
                throw new InsufficientStockException("Insufficient stock for "+product.getName());
            product.setStock(product.getStock()-cartItem.getQuantity());
            inventoryTransactions.save(InventoryTransaction.builder().product(product)
                .quantityChange(-cartItem.getQuantity()).reason("ORDER_PLACED").build());
            OrderItem item=OrderItem.builder().order(order).product(product).quantity(cartItem.getQuantity())
                .productName(product.getName()).unitPrice(product.getPrice()).build();
            order.getItems().add(item);
            total=total.add(product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity())));
        }
        order.setTotal(CartPricing.total(total));
        Order saved=orders.save(order);
        Payment payment=Payment.builder().order(saved).amount(saved.getTotal()).status(PaymentStatus.PENDING).build();
        saved.setPayment(payments.save(payment));
        cartItems.deleteAll(cart.getItems());
        cart.getItems().clear();
        return saved;
    }
    @Transactional(readOnly=true)
    public List<Order> customerOrders(UserAccount user){
        List<Order> customerOrders=orders.findByUser(user);
        customerOrders.forEach(this::initializeOrderDetails);
        return customerOrders;
    }
    @Transactional(readOnly=true)
    public Order customerOrder(UserAccount user,Long id){
        Order order=orders.findById(id).orElseThrow(()->new ResourceNotFoundException("Order not found"));
        if(!order.getUser().getId().equals(user.getId()))throw new UnauthorizedOperationException("Order does not belong to this user");
        initializeOrderDetails(order);
        return order;
    }
    @Transactional(readOnly=true)
    public Page<Order> adminOrders(OrderStatus status,Pageable pageable) {
        Page<Order> page=status==null?orders.findAll(pageable):orders.findByStatus(status,pageable);
        page.forEach(this::initializeOrderDetails);
        return page;
    }
    @Transactional
    public Order updateStatus(Long orderId,OrderStatus next){
        Order order=orders.findById(orderId).orElseThrow(()->new ResourceNotFoundException("Order not found"));
        if(!order.getStatus().canTransitionTo(next))
            throw new InvalidOrderException("Invalid order status transition");
        order.setStatus(next);
        initializeOrderDetails(order);
        return orders.save(order);
    }
    @Transactional
    public Order cancel(UserAccount user,Long id){
        Order order=customerOrder(user,id);
        if(order.getStatus()==OrderStatus.DELIVERED || order.getStatus()==OrderStatus.CANCELLED
            || order.getStatus()==OrderStatus.SHIPPED)
            throw new InvalidOrderException("Order cannot be cancelled");
        for(OrderItem item:order.getItems()){
            Product product=item.getProduct();
            product.setStock(product.getStock()+item.getQuantity());
            inventoryTransactions.save(InventoryTransaction.builder().product(product)
                .quantityChange(item.getQuantity()).reason("ORDER_CANCELLED").build());
        }
        order.setStatus(OrderStatus.CANCELLED);
        if(order.getPayment()!=null)order.getPayment().setStatus(PaymentStatus.REFUNDED);
        return orders.save(order);
    }
    private void initializeOrderDetails(Order order) {
        order.getItems().forEach(item -> item.getProduct().getName());
        if(order.getPayment()!=null)order.getPayment().getStatus();
    }
}
