package com.shopsphere.controller;

import com.shopsphere.entity.UserAccount;
import com.shopsphere.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping({"/api/v1/users","/api/users"}) @RequiredArgsConstructor
public class UserController {
    private final UserRepository users;
    @GetMapping("/profile")
    public Map<String,Object> profile(Authentication authentication){
        UserAccount u=users.findByEmail(authentication.getName()).orElseThrow();
        return Map.of("id",u.getId(),"name",u.getName(),"email",u.getEmail(),"roles",u.getRoles(),"active",u.isActive());
    }
}
