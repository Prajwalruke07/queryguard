package io.github.prajwalruke07.queryguard.web;

import java.io.IOException;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * There is no login, so only requests addressed to this machine by name are served. This stops a
 * web page from reaching the server by pointing its own domain at 127.0.0.1 (DNS rebinding).
 */
@Component
class LocalOnlyFilter extends OncePerRequestFilter {

    private static final Set<String> HOSTS = Set.of("localhost", "127.0.0.1", "[::1]");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String origin = request.getHeader("Origin");
        boolean local = HOSTS.contains(request.getServerName())
                && (origin == null || origin.matches("https?://(localhost|127\\.0\\.0\\.1|\\[::1])(:\\d+)?"));
        if (local) chain.doFilter(request, response);
        else response.sendError(HttpServletResponse.SC_FORBIDDEN, "Local requests only");
    }
}
