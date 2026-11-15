package com.pranav.erdb.interceptor;

import com.pranav.erdb.entity.User;
import com.pranav.erdb.model.UserContext;
import com.pranav.erdb.service.TokenService;
import com.pranav.erdb.service.UserService;
import com.pranav.erdb.utils.Constants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserValidationInterceptor implements HandlerInterceptor {

    private final TokenService tokenService;
    private final UserService userService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // Get access token from Authorization header
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Missing or invalid Authorization header for path: {}", request.getRequestURI());
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            return false;
        }

        String token = authHeader.substring(7);
        String userId = tokenService.validateAccessToken(token);

        if (userId == null) {
            log.warn("Invalid token for path: {}", request.getRequestURI());
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            return false;
        }

        User user = userService.getActiveUserById(userId);
        if (user == null) {
            log.error("No active user found with id {}", userId);
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            return false;
        }

        UserContext userContext = UserContext.builder().userId(userId).email(user.getEmail()).name(user.getName()).build();

        request.setAttribute(Constants.USER_CONTEXT_HEADER, userContext);

        request.setAttribute("x-user-id", userId);
        return true;
    }
}
