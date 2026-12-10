package org.vulnfollowup.security;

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
import java.util.Map;

/**
 * Se ejecuta en cada peticion: si trae "Authorization: Bearer <token>" y el token
 * es valido, deja al usuario autenticado con su rol (ROLE_ADMIN, ROLE_ANALYST, ROLE_VIEWER).
 * Si no trae token o no es valido, la peticion sigue sin autenticar y
 * Spring Security responde 401 en las rutas protegidas.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Map<String, Object> claims = jwtService.read(header.substring(7));
                String username = (String) claims.get("sub");
                String role = (String) claims.get("role");
                var auth = new UsernamePasswordAuthenticationToken(username, null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role)));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (Exception e) {
                // Token no valido o caducado: no se autentica
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
