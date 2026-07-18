package com.internlink.internlink_ai_service.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final SuspensionChecker suspensionChecker;

    public JwtAuthenticationFilter(JwtService jwtService, SuspensionChecker suspensionChecker) {
        this.jwtService = jwtService;
        this.suspensionChecker = suspensionChecker;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                     HttpServletResponse response,
                                     FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                AuthenticatedAccount account = jwtService.parseToken(token);
                if (suspensionChecker.isBlocked(account, account.issuedAt())) {
                    SecurityContextHolder.clearContext();
                } else {
                    var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + account.role().name()));
                    var authentication = new UsernamePasswordAuthenticationToken(account, null, authorities);
                    SecurityContextHolder.getContext().setAuthentication(authentication);

                    String renewedToken = jwtService.generateToken(account.id(), account.email(), account.role());
                    response.setHeader("X-Renewed-Token", renewedToken);
                }
            } catch (Exception ex) {
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}
