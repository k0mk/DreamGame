package com.example.demo.handler;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
// ... (other imports)
import org.springframework.stereotype.Component;

import com.example.demo.dto.User;
import com.example.demo.service.UserService;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final UserService userService;
    private static final Logger log = LoggerFactory.getLogger(CustomAuthenticationSuccessHandler.class);

    public CustomAuthenticationSuccessHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        
        Object principal = authentication.getPrincipal();
        long user_id = 0; // Renamed to user_id as per snake_case

        // Only handle OAuth2 login now
        if (principal instanceof OAuth2User) {
            OAuth2User oauthUser = (OAuth2User) principal;
            String email = oauthUser.getAttribute("email");
            User localUser = userService.findByLoginId(email); // findByLoginId expects login_id, which is the email
            if (localUser != null) {
                user_id = localUser.getUser_id();
            } else {
                // If OAuth user is new, register them implicitly or redirect to a registration flow
                // CustomOAuth2UserService should handle the registration part implicitly.
            }
        }

        // 3. 사용자 ID를 찾았으면 세션에 기록
        if (user_id != 0) {
            HttpSession session = request.getSession();
            log.info("SuccessHandler: Setting 'logInUser' attribute in session {} to: {}", session.getId(), user_id);
            session.setAttribute("logInUser", user_id);
        } else {
            log.warn("SuccessHandler: user_id is 0, not setting session attribute.");
        }

        // 4. 로그인 성공 후 기본 URL로 리디렉션
        response.sendRedirect("/");
    }
}
