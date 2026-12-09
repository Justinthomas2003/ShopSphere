package com.shopsphere.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.cors.*;

import java.io.IOException;
import java.util.List;

@Configuration @RequiredArgsConstructor
public class SecurityConfig {
    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e
                .authenticationEntryPoint((request,response,exception) ->
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED,"Unauthorized"))
                .accessDeniedHandler((request,response,exception) ->
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST,"/api/v1/auth/register","/api/auth/register","/api/v1/auth/login","/api/auth/login","/api/v1/auth/refresh","/api/auth/refresh","/api/v1/auth/logout","/api/auth/logout").permitAll()
                .requestMatchers("/swagger-ui/**","/swagger-ui.html","/v3/api-docs/**","/actuator/health").permitAll()
                .requestMatchers(HttpMethod.GET,"/api/v1/products/**","/api/products/**","/api/v1/categories/**","/api/categories/**").permitAll()
                .requestMatchers(HttpMethod.POST,"/api/v1/products/**","/api/products/**","/api/v1/categories/**","/api/categories/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT,"/api/v1/products/**","/api/products/**","/api/v1/categories/**","/api/categories/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE,"/api/v1/products/**","/api/products/**","/api/v1/categories/**","/api/categories/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT,"/api/v1/orders/*/status","/api/orders/*/status").hasRole("ADMIN")
                .requestMatchers("/api/v1/admin/**","/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .addFilterBefore(jwtFilter(), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
    @Bean
    public OncePerRequestFilter jwtFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)
                throws ServletException,IOException {
                String header=request.getHeader("Authorization");
                if (header != null && header.startsWith("Bearer ")) {
                    try {
                        String email=jwtService.extractEmail(header.substring(7));
                        var user=userDetailsService.loadUserByUsername(email);
                        SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(user,null,user.getAuthorities()));
                    } catch (Exception ignored) {}
                }
                chain.doFilter(request,response);
            }
        };
    }
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration c=new CorsConfiguration();
        c.setAllowedOrigins(List.of("http://localhost:5173","http://127.0.0.1:5173"));
        c.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));
        c.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource s=new UrlBasedCorsConfigurationSource();
        s.registerCorsConfiguration("/**",c);
        return s;
    }
}
