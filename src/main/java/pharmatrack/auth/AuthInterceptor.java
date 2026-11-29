package pharmatrack.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final AccessPolicy accessPolicy;

    public AuthInterceptor(AccessPolicy accessPolicy) {
        this.accessPolicy = accessPolicy;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {

        SessionUser user = SessionUser.from(request.getSession(false));

        if (user == null) {
            return reject(request, response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Your session has expired. Please log in again.", "/login");
        }

        if (!accessPolicy.canAccess(user.role(), request.getServletPath())) {
            return reject(request, response, HttpServletResponse.SC_FORBIDDEN,
                    "You don't have permission to do that.", accessPolicy.homePath(user.role()));
        }

        // stops the browser's back button from showing protected pages after logout
        response.setHeader("Cache-Control", "no-store");
        return true;
    }

    // Page visits get redirected. fetch() calls get a JSON error, so getResponseData() can show it.
    private boolean reject(HttpServletRequest request, HttpServletResponse response,
                           int status, String message, String redirectPath) throws IOException {
        String accept = request.getHeader("Accept");
        boolean isPageVisit = "GET".equals(request.getMethod()) && accept != null && accept.contains("text/html");

        if (isPageVisit) {
            response.sendRedirect(request.getContextPath() + redirectPath);
        } else {
            response.setStatus(status);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"error\":\"" + message + "\"}");
        }
        return false;
    }
}