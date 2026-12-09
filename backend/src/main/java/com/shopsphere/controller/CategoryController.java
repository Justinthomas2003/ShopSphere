package com.shopsphere.controller;

import com.shopsphere.entity.Category;
import com.shopsphere.repository.CategoryRepository;
import com.shopsphere.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.shopsphere.exception.ResourceNotFoundException;
import com.shopsphere.exception.InvalidOrderException;

@RestController @RequestMapping({"/api/v1/categories","/api/categories"}) @RequiredArgsConstructor
public class CategoryController {
    private final CategoryRepository categories;
    private final ProductRepository products;
    @GetMapping public List<Category> all(){return categories.findAll();}
    @GetMapping("/{id}")
    public Category get(@PathVariable Long id){return categories.findById(id).orElseThrow(()->new ResourceNotFoundException("Category not found")); }
    @PostMapping public ResponseEntity<Category> create(@RequestBody Category c){
        c.setId(null);return ResponseEntity.status(HttpStatus.CREATED).body(categories.save(c));}
    @PutMapping("/{id}")
    public Category update(@PathVariable Long id,@RequestBody Category input){
        Category c=get(id);c.setName(input.getName());c.setSlug(input.getSlug());c.setImageUrl(input.getImageUrl());
        return categories.save(c);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id){
        Category c=get(id);
        if(products.countByCategoryId(id)>0)
            throw new InvalidOrderException("Category still contains products");
        categories.delete(c);return ResponseEntity.noContent().build();
    }
}
