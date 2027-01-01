package mk.thesishub.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Set;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Reject ambiguous scalar parameters before MVC converts the first value. */
@Configuration
public class MutationParameters implements WebMvcConfigurer, HandlerInterceptor {
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!"POST".equals(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        for (var pair : request.getParameterMap().entrySet()) {
            String key = pair.getKey();
            if (pair.getValue().length == 1) {
                continue;
            }
            if (path.equals("/thesis-match") && Set.of("area", "tech").contains(key)) {
                continue;
            }
            if (path.startsWith("/thesis-builder/") && key.equals("outputs")) {
                continue;
            }
            if (path.startsWith("/mentor/topics/") && key.equals("tech")) {
                continue;
            }
            if (Set.of("/mentor/profile", "/admin/users/new").contains(path) && key.equals("areas")) {
                continue;
            }
            response.setStatus(400);
            return false;
        }
        if (path.matches("/(student|mentor)/requests/[0-9]+(/copy)?")
                && request.getParameter("action") == null && !path.endsWith("/copy")) {
            response.setStatus(400);
            return false;
        }
        if (path.endsWith("/copy") && (request.getParameter("key") != null || request.getParameter("action") != null)) {
            response.setStatus(400);
            return false;
        }
        return true;
    }
}
