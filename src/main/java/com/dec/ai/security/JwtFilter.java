package com.dec.ai.security; // Declares this class belongs to the security package.

import io.jsonwebtoken.Claims; // JWT payload (subject, role, and other claims).
import io.jsonwebtoken.JwtException; // Thrown when a token is invalid or expired.
import jakarta.servlet.FilterChain; // Lets this filter pass the request to the next filter.
import jakarta.servlet.ServletException; // Checked exception filters can throw.
import jakarta.servlet.http.HttpServletRequest; // Incoming HTTP request.
import jakarta.servlet.http.HttpServletResponse; // Outgoing HTTP response.
import java.io.IOException; // Checked I/O exception filters can throw.
import java.util.List; // Used to pass the user's authorities as a list.
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken; // Spring Security auth object for the current user.
import org.springframework.security.core.authority.SimpleGrantedAuthority; // One granted role, such as ROLE_USER.
import org.springframework.security.core.context.SecurityContextHolder; // Holds the authenticated user for this request thread.
import org.springframework.web.filter.OncePerRequestFilter; // Base class that runs the filter once per HTTP request.

public class JwtFilter extends OncePerRequestFilter { // Runs before controllers and authenticates requests that carry a JWT.
    private final JwtService jwtService; // Service that parses and validates tokens.

    public JwtFilter(JwtService jwtService) { // Spring injects JwtService when it creates this filter.
        this.jwtService = jwtService; // Stores the service for use in doFilterInternal.
    }

    @Override // Replaces the empty method from OncePerRequestFilter.
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException { // Runs for every request; req/res are the HTTP call, chain continues the pipeline.
        String header = req.getHeader("Authorization"); // Reads the Authorization header, or null if it is missing.
        if (header != null && header.startsWith("Bearer ")) { // Continues only when the header is a Bearer token.
            try { // Catches bad tokens so a bad JWT does not crash the request.
                Claims claims = jwtService.parse(header.substring(7)); // Drops the "Bearer " prefix and parses the raw JWT.
                var authority = new SimpleGrantedAuthority("ROLE_" + claims.get("role", String.class)); // Builds a Spring role from the token's role claim.
                var auth = new UsernamePasswordAuthenticationToken(
                        claims.getSubject(), null, List.of(authority)); // User id is the subject; no password; one role.
                SecurityContextHolder.getContext().setAuthentication(auth); // Marks this request as authenticated.
            } catch (JwtException e) { // Token is missing, malformed, or expired.
                SecurityContextHolder.clearContext(); // Leaves the request unauthenticated.
            }
        }
        chain.doFilter(req, res); // Always continues to the rest of the filter chain and the controller.
    }
}
