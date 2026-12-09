package com.shopsphere.controller;

import com.shopsphere.entity.OrderStatus;
import com.shopsphere.entity.Product;
import com.shopsphere.entity.UserAccount;
import com.shopsphere.exception.ResourceNotFoundException;
import com.shopsphere.repository.*;
import com.shopsphere.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

@RestController @RequestMapping({"/api/v1/admin","/api/admin"}) @RequiredArgsConstructor
public class AdminController {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final UserRepository users;
    private final OrderRepository orderRepository;
    private final OrderService orderService;

    @GetMapping("/products")
    public Page<Product> productList(@RequestParam(defaultValue="0") int page,
                                     @RequestParam(defaultValue="100") int size,
                                     @RequestParam(defaultValue="id") String sort,
                                     @RequestParam(defaultValue="desc") String direction){
        Sort sortOrder=direction.equalsIgnoreCase("desc")?Sort.by(sort).descending():Sort.by(sort).ascending();
        return products.findAll(PageRequest.of(page,size,sortOrder));
    }

    @GetMapping("/dashboard")
    public Map<String,Object> dashboard(){
        long lowStock=products.findAll().stream().filter(p->p.getStock()!=null && p.getStock()<10).count();
        BigDecimal revenue=orderRepository.findAll().stream().filter(o->o.getStatus()==OrderStatus.DELIVERED)
            .map(o->o.getTotal()).reduce(BigDecimal.ZERO,BigDecimal::add);
        return Map.of("totalProducts",products.count(),"totalCategories",categories.count(),
            "totalCustomers",users.countCustomers(),"totalOrders",orderRepository.count(),"revenue",revenue,
            "lowStockProducts",lowStock);
    }
    @GetMapping("/orders")
    public Page<?> orderList(@RequestParam(required=false) OrderStatus status,@RequestParam(defaultValue="0") int page,
                             @RequestParam(defaultValue="20") int size){
        Pageable pageable=PageRequest.of(page,size,Sort.by("id").descending());
        return orderService.adminOrders(status,pageable);
    }
    @GetMapping("/customers")
    public List<Map<String,Object>> customers(){
        return users.findAll().stream().map(u->Map.<String,Object>of(
            "id",u.getId(),"name",u.getName(),"email",u.getEmail(),"active",u.isActive(),"roles",u.getRoles())).toList();
    }
    @GetMapping("/reports/sales")
    public Map<String,Object> sales(){
        Map<String,Long> statusCounts=new LinkedHashMap<>();
        for(OrderStatus status:OrderStatus.values())statusCounts.put(status.name(),orderRepository.findAll().stream().filter(o->o.getStatus()==status).count());
        return Map.of("ordersByStatus",statusCounts);
    }
    @GetMapping("/reports/inventory")
    public List<?> inventory(){return products.findAll().stream().filter(p->p.getStock()!=null && p.getStock()<10).toList();}
    public record CustomerStatusRequest(boolean active){}
    public record StockRequest(int stock){}
    @PutMapping("/customers/{id}/status")
    public Object customerStatus(@PathVariable Long id,@RequestBody CustomerStatusRequest request){
        UserAccount customer=users.findById(id).orElseThrow(()->new ResourceNotFoundException("Customer not found"));
        customer.setActive(request.active());
        return users.save(customer);
    }
    @PutMapping("/inventory/{productId}")
    public Object updateStock(@PathVariable Long productId,@RequestBody StockRequest request){
        if(request.stock()<0)throw new IllegalArgumentException("Stock cannot be negative");
        var product=products.findById(productId).orElseThrow(()->new ResourceNotFoundException("Product not found"));
        product.setStock(request.stock());
        return products.save(product);
    }
}
