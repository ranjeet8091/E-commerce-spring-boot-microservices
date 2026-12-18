package com.api_gatway.api_gatway.filter;

import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Predicate;

@Component
public class RouteValidator {

    // Yeh endpoints bina JWT token ke seedha downstream service mein jayenge
    public static final List<String> openApiEndpoints = List.of(
            "/api/auth/register",
            "/api/auth/login"
    );

    public Predicate<ServerHttpRequest> isSecured = request -> {
        String path = request.getURI().getPath();

        // 1. Register aur Login public hain
        boolean isOpenAuthPath = openApiEndpoints.stream()
                .anyMatch(uri -> path.equalsIgnoreCase(uri));

        // 2. Product catalog dekhna (GET /api/products...) bhi bina login ke allow kar sakte hain
        boolean isPublicProductGet = request.getMethod() == HttpMethod.GET
                && path.startsWith("/api/products");

        return !(isOpenAuthPath || isPublicProductGet);
    };
}