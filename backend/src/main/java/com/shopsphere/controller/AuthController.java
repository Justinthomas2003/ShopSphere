package com.shopsphere.controller;

import com.shopsphere.entity.UserAccount;
import com.shopsphere.repository.UserRepository;
import com.shopsphere.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;
import java.util.Set;

@RestController @RequestMapping({"/api/v1/auth","/api/auth"}) @RequiredArgsConstructor
public class AuthController {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwt;

    public record RegisterRequest(@NotBlank @Size(max=100) String name,
                                  @NotBlank @Email String email,
                                  @NotBlank @Size(min=8,max=100) String password) {}
    public record LoginRequest(@NotBlank @Email String email,@NotBlank String password) {}
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest r) {
        if (users.findByEmail(r.email()).isPresent()) return ResponseEntity.status(409).body(Map.of("message","Email already registered"));
        if (r.password()==null || r.password().length()<8) return ResponseEntity.badRequest().body(Map.of("message","Password must be at least 8 characters"));
        UserAccount u=UserAccount.builder().name(r.name()).email(r.email().toLowerCase())
            .password(encoder.encode(r.password())).active(true).roles(Set.of("ROLE_USER")).build();
        users.save(u);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("accessToken",jwt.generateToken(u.getEmail(),u.getRoles()),
            "name",u.getName(),"email",u.getEmail(),"roles",u.getRoles()));
    }
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest r) {
        try {
            String email=r.email().toLowerCase();
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email,r.password()));
            UserAccount u=users.findByEmail(email).orElseThrow();
            return ResponseEntity.ok(Map.of("accessToken",jwt.generateToken(u.getEmail(),u.getRoles()),
                "name",u.getName(),"email",u.getEmail(),"roles",u.getRoles()));
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message","Invalid email or password"));
        }
    }
    @PostMapping("/refresh") public ResponseEntity<?> refresh(){return ResponseEntity.ok(Map.of("message","Use login to refresh in this demo")); }
    @GetMapping("/profile")
    public Map<String,Object> profile(Authentication authentication){
        UserAccount u=users.findByEmail(authentication.getName()).orElseThrow();
        return Map.of("id",u.getId(),"name",u.getName(),"email",u.getEmail(),"roles",u.getRoles(),"active",u.isActive());
    }
    @PostMapping("/logout") public ResponseEntity<Void> logout(){return ResponseEntity.noContent().build();}
}
