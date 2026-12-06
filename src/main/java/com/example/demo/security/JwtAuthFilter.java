package com.example.demo.security;

import com.example.demo.user.User;
import com.example.demo.user.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository users;

    public JwtAuthFilter(JwtService jwtService, UserRepository users) {
        this.jwtService = jwtService;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                JwtService.TokenClaims claims = jwtService.parse(header.substring(7).trim());
                users.findByEmail(claims.subject())
                        .filter(User::isActive)
                        .ifPresent(user -> {
                            UsernamePasswordAuthenticationToken authentication =
                                    new UsernamePasswordAuthenticationToken(user.getEmail(), null,
                                            List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
                            authentication.setDetails(user.getId());
                            SecurityContextHolder.getContext().setAuthentication(authentication);
                        });
            } catch (RuntimeException ex) {
                // Invalid or expired token: leave the request unauthenticated so the
                // entry point answers 401 with the JSON body expected by the frontend.
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
