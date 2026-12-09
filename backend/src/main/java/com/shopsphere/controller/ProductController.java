package com.shopsphere.controller;

import com.shopsphere.entity.Product;
import com.shopsphere.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.math.BigDecimal;

@RestController @RequestMapping({"/api/v1/products","/api/products"}) @RequiredArgsConstructor
public class ProductController {
    private final ProductRepository products;

    @GetMapping
    public Page<Product> list(@RequestParam(defaultValue="0") int page,
                              @RequestParam(defaultValue="12") int size,
                              @RequestParam(defaultValue="id") String sort,
                              @RequestParam(defaultValue="asc") String direction) {
        Sort s=direction.equalsIgnoreCase("desc")?Sort.by(sort).descending():Sort.by(sort).ascending();
        return products.findByActiveTrue(PageRequest.of(page,size,s));
    }
    @GetMapping("/{id}")
    public ResponseEntity<?> get(@PathVariable Long id) {
        return products.findByIdAndActiveTrue(id)
            .<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message","Product not found")));
    }
    @GetMapping("/search")
    public Page<Product> search(@RequestParam(required=false) String keyword,
                                @RequestParam(required=false) String q,
                                @RequestParam(required=false) Long categoryId,
                                @RequestParam(required=false) Long brandId,
                                @RequestParam(required=false) BigDecimal minPrice,
                                @RequestParam(required=false) BigDecimal maxPrice,
                                @RequestParam(required=false) Boolean inStock,
                                @RequestParam(defaultValue="0") int page,
                                @RequestParam(defaultValue="12") int size,
                                @RequestParam(defaultValue="id") String sortBy,
                                @RequestParam(defaultValue="asc") String direction) {
        if(page<0||size<1||size>100)throw new IllegalArgumentException("Invalid pagination parameters");
        String term=keyword!=null?keyword:q;
        Sort sort=direction.equalsIgnoreCase("desc")?Sort.by(sortBy).descending():Sort.by(sortBy).ascending();
        return products.search(term,categoryId,brandId,minPrice,maxPrice,inStock,PageRequest.of(page,size,sort));
    }
    @PostMapping
    public ResponseEntity<Product> create(@Valid @RequestBody Product product) {
        product.setId(null);
        return ResponseEntity.status(HttpStatus.CREATED).body(products.save(product));
    }
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id,@Valid @RequestBody Product input) {
        return products.findById(id).<ResponseEntity<?>>map(p -> {
            p.setName(input.getName()); p.setDescription(input.getDescription()); p.setPrice(input.getPrice());
            p.setOriginalPrice(input.getOriginalPrice()); p.setImageUrl(input.getImageUrl()); p.setStock(input.getStock());
            p.setActive(input.isActive()); p.setCategory(input.getCategory()); p.setBrand(input.getBrand());
            return ResponseEntity.ok(products.save(p));
        }).orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message","Product not found")));
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) { products.deleteById(id); return ResponseEntity.noContent().build(); }
}
