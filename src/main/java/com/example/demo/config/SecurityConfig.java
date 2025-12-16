package com.example.demo.config;

import com.example.demo.handler.CustomAuthenticationSuccessHandler;
import com.example.demo.oauth.CustomOAuth2UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
// No longer need PasswordEncoder as traditional password login is removed.
// import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
// import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomOAuth2UserService customOAuth2UserService;
    private final CustomAuthenticationSuccessHandler authenticationSuccessHandler;

    public SecurityConfig(CustomOAuth2UserService customOAuth2UserService, CustomAuthenticationSuccessHandler authenticationSuccessHandler) {
        this.customOAuth2UserService = customOAuth2UserService;
        this.authenticationSuccessHandler = authenticationSuccessHandler;
    }

    // No longer need a PasswordEncoder bean
    // @Bean
    // public PasswordEncoder passwordEncoder() {
    //     return new BCryptPasswordEncoder();
    // }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .sessionManagement(session -> session
                .sessionFixation().changeSessionId()
            )
            .authorizeHttpRequests(authz -> authz
                // 인증이 필요 없는 경로들
                .requestMatchers("/static/**", "/css/**", "/js/**", "/resource/**", "/image/**", "/favicon.ico").permitAll()
                .requestMatchers("/", "/oauth2/**", "/login/oauth2/**").permitAll() // Only permit home and OAuth2 related paths
                // 나머지 모든 요청은 인증 필요
                .anyRequest().authenticated()
            )
            // Remove formLogin configuration
            // .formLogin(form -> form
            //     .loginPage("/member/login")
            //     .loginProcessingUrl("/member/do-login")
            //     .successHandler(authenticationSuccessHandler)
            //     .failureUrl("/member/login?error=true")
            //     .permitAll()
            // )
            .logout(logout -> logout
                .logoutUrl("/member/logout")
                .logoutSuccessUrl("/")
            )
            .oauth2Login(oauth2 -> oauth2
                // .loginPage("/member/login") // Removed: No longer needed as we go directly to OAuth2 provider
                .successHandler(authenticationSuccessHandler) // 커스텀 성공 핸들러 적용
                .userInfoEndpoint(userInfo -> userInfo
                     .userService(customOAuth2UserService)
                )
            );

        // CSRF 비활성화 (API 서버로 사용하거나, CSRF 토큰을 프론트에서 제대로 처리할 자신이 없다면)
        // 실 프로덕션에서는 CSRF 보호를 활성화하는 것이 안전합니다.
        http.csrf(csrf -> csrf.disable());

        return http.build();
    }
}
