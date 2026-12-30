package com.example.dairy_backend.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.*;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwtService;

    @Override
    @SuppressWarnings("unchecked")
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String auth = req.getHeader("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            try {
                Claims claims = jwtService.parseAndValidate(auth.substring(7));
                if ("access".equals(claims.get("type", String.class))) {
                    Long userId = Long.valueOf(claims.getSubject());
                    Set<String> roles = new HashSet<>((List<String>) claims.get("roles"));
                    Set<String> perms = new HashSet<>((List<String>) claims.get("permissions"));
                    List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                    roles.forEach(r -> authorities.add(new SimpleGrantedAuthority("ROLE_" + r)));
                    perms.forEach(p -> authorities.add(new SimpleGrantedAuthority(p)));

                    var principal = new CurrentUser(userId, roles, perms);
                    var token = new UsernamePasswordAuthenticationToken(principal, null, authorities);

                    SecurityContextHolder.getContext().setAuthentication(token);
                    System.out.println("AUTHORITIES = " +
                            SecurityContextHolder.getContext().getAuthentication().getAuthorities());
                }
            } catch (JwtException | IllegalArgumentException ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(req, res);
    }
}
