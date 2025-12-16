package com.example.demo.util;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Scope;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

import com.example.demo.dto.User;
import com.example.demo.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.Getter;

@Component
@Scope(value = "request", proxyMode = ScopedProxyMode.TARGET_CLASS)
public class Req {

    private static final Logger log = LoggerFactory.getLogger(Req.class);

    @Autowired
    private UserService userService;

    @Getter
    private long logInUser;

    private HttpServletResponse resp;
    private HttpSession session;

    // The constructor is no longer responsible for initialization
    public Req() {}

    public void init(HttpServletRequest request, HttpServletResponse response) {
        this.resp = response;
        this.logInUser = 0; // Initialize to 0

        if (request != null) {
            this.session = request.getSession();
            log.info("Req.init() called for URI: {}", request.getRequestURI());
            log.info("Session ID: {}", this.session.getId());

            // 1. Try to get from session attribute first (set by CustomAuthenticationSuccessHandler)
            Object logInUserAttr = this.session.getAttribute("logInUser");
            log.info("Session attribute 'logInUser': {}", logInUserAttr);

            if (logInUserAttr != null) {
                this.logInUser = (long) logInUserAttr;
                log.info("logInUser field set from session attribute: {}", this.logInUser);
                return; // Found it, no need for fallback
            }

            // 2. Fallback: If not in session, try to get from SecurityContext
            log.info("Session attribute not found. Falling back to SecurityContext.");
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            log.info("Authentication from SecurityContextHolder: {}", authentication);

            if (authentication != null && authentication.isAuthenticated() && authentication.getPrincipal() instanceof OAuth2User) {
                OAuth2User oauthUser = (OAuth2User) authentication.getPrincipal();
                String email = oauthUser.getAttribute("email");
                log.info("Found authenticated user in SecurityContext. Email: {}", email);
                
                if (email != null) {
                    User user = userService.findByLoginId(email);
                    if (user != null) {
                        this.logInUser = user.getUser_id();
                        log.info("logInUser field set from SecurityContext fallback: {}", this.logInUser);
                        // Also set it in the session for subsequent requests handled by the original logic
                        this.session.setAttribute("logInUser", this.logInUser);
                    } else {
                        log.warn("User from SecurityContext not found in DB. Email: {}", email);
                    }
                }
            } else {
                log.info("No authenticated user found in SecurityContext.");
            }
        }
    }

    public void jsPrintReplace(String msg, String uri) {
        if (this.resp != null) {
            this.resp.setContentType("text/html; charset=UTF-8;");
            try {
                this.resp.getWriter().append(Util.jsReplace(msg, uri));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public void login(long logInUser) {
        if (this.session != null) {
            log.info("Setting 'logInUser' attribute in session {} to: {}", this.session.getId(), logInUser);
            this.session.setAttribute("logInUser", logInUser);
        }
    }

    public void logout() {
        if (this.session != null) {
            log.info("Invalidating session: {}", this.session.getId());
            this.session.invalidate();
        }
    }
}