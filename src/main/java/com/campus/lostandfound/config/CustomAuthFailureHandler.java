package com.campus.lostandfound.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class CustomAuthFailureHandler extends SimpleUrlAuthenticationFailureHandler {
    private static final int MAX_FAILURES_PER_IP = 12;
    private static final long WINDOW_SECONDS = 900;
    private final ConcurrentHashMap<String, AttemptWindow> attempts = new ConcurrentHashMap<>();

    private record AttemptWindow(AtomicInteger count, long startedAt) {}

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException exception) throws IOException, ServletException {
        String ip = request.getRemoteAddr();
        long now = Instant.now().getEpochSecond();
        AttemptWindow window = attempts.compute(ip, (key, old) -> {
            if (old == null || now - old.startedAt() >= WINDOW_SECONDS) {
                return new AttemptWindow(new AtomicInteger(1), now);
            }
            old.count().incrementAndGet();
            return old;
        });

        if (window.count().get() > MAX_FAILURES_PER_IP) {
            response.sendError(429, "Too many login attempts. Try again later.");
            return;
        }

        // Do not disclose whether a roll number exists, or let a visitor lock out another user.
        setDefaultFailureUrl("/login?error");
        super.onAuthenticationFailure(request, response, exception);
    }
}
