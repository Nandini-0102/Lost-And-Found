package com.campus.lostandfound.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import java.io.IOException;

/** Resets the failed-attempt counter after a successful login. */
@Component
public class CustomAuthSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {
    public CustomAuthSuccessHandler() {}

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        String target = authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))
                ? "/admin/dashboard"
                : authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SECURITY"))
                ? "/security/dashboard" : "/dashboard";
        response.sendRedirect(request.getContextPath() + target);
    }
}
