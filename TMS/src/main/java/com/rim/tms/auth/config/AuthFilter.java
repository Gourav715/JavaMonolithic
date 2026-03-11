package com.rim.tms.auth.config;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.rim.tms.auth.domain.User;
import com.rim.tms.auth.model.PermissionModel;
import com.rim.tms.auth.repo.AuthUserRepo;
import com.rim.tms.auth.service.PermissionService;
import com.rim.tms.auth.utils.JwtUtil;
import com.rim.tms.auth.utils.TokenBlacklistService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class AuthFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private AuthUserRepo userRepository;

    @Autowired
    private TokenBlacklistService tokenBlacklistService;

    @Autowired
    private PermissionService permissionService;

//    @Value("${auth.service.url}")
//    private String authServiceUrl;

    private static final List<String> PUBLIC_URLS = List.of(

            "/auth/authenticate/signin",
            "/auth/authenticate/refresh",
            "/auth/authenticate/forgot-password",
            "/auth/authenticate/reset-password",
            "/auth/authenticate/generateOtp",
            "/auth/authenticate/signup",

            "/swagger-ui",
            "/v3/api-docs",
            "/swagger-ui.html",

            "/actuator"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
                                    throws ServletException, IOException {

        String path = request.getRequestURI();

        // allow CORS
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        // skip public urls
        if (isPublic(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Missing Authorization header");
            return;
        }

        String token = authHeader.substring(7);

        if (!jwtUtil.validateToken(token)) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Invalid token");
            return;
        }

        if (jwtUtil.isTokenExpired(token)) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Token expired");
            return;
        }

        if (tokenBlacklistService.isBlocked(token)) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "User logged out");
            return;
        }

        String email = jwtUtil.extractEmail(token);
        String role = jwtUtil.getRole(token);

        String resource = extractResource(path);
        String scope = extractScope(path);

        boolean permission = checkPermission(role, resource, scope);

        if (!permission) {
            response.sendError(HttpStatus.FORBIDDEN.value(), "Access Denied");
            return;
        }

        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);

        if (user != null) {

            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(user, null, List.of());

            SecurityContextHolder.getContext().setAuthentication(auth);
        }

        filterChain.doFilter(request, response);
    }

    private boolean isPublic(String path) {

        for (String url : PUBLIC_URLS) {
            if (path.startsWith(url)) {
                return true;
            }
        }

        return false;
    }

    private String extractResource(String path) {

        if (path == null || path.isEmpty())
            return null;

        String[] parts = path.split("/");

        if (parts.length > 2) {
            return parts[2].toUpperCase();
        }

        return null;
    }

    private String extractScope(String path) {

        if (path == null || path.isEmpty())
            return null;

        String[] parts = path.split("/");

        if (parts.length > 2) {
            return parts[parts.length - 1].toUpperCase();
        }

        return null;
    }

    private boolean checkPermission(String role, String resource, String scope) {

        if ("AUTHENTICATE".equalsIgnoreCase(resource) &&
                "LOGOUT".equalsIgnoreCase(scope)) {
            return true;
        }
        PermissionModel permissionModel = new PermissionModel();
        permissionModel.setRoleName(role);
        permissionModel.setResourceName(resource);
        permissionModel.setScopeName(scope);
        
        Map<String, Object> response = permissionService.checkPermission(permissionModel);
        
        return response.get("status").equals(true)?true:false;
    }
}