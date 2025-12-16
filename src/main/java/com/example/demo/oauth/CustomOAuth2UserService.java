package com.example.demo.oauth;

import com.example.demo.dao.UserMapper;
import com.example.demo.dto.User;
import com.example.demo.oauth.dto.OAuthAttributes;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

@Service
public class CustomOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final UserMapper userMapper;

    public CustomOAuth2UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2UserService<OAuth2UserRequest, OAuth2User> delegate = new DefaultOAuth2UserService();
        OAuth2User oAuth2User = delegate.loadUser(userRequest);

        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        String userNameAttributeName = userRequest.getClientRegistration().getProviderDetails()
                .getUserInfoEndpoint().getUserNameAttributeName();

        OAuthAttributes attributes = OAuthAttributes.of(registrationId, userNameAttributeName, oAuth2User.getAttributes());

        User user = saveOrUpdate(attributes);

        // 여기서 반환되는 DefaultOAuth2User가 Spring Security의 Authentication 객체로 감싸짐
        // 이 Authentication 객체의 Principal이 바로 이 DefaultOAuth2User가 된다.
        return new DefaultOAuth2User(
                Collections.singleton(new SimpleGrantedAuthority("ROLE_USER")),
                attributes.getAttributes(),
                attributes.getNameAttributeKey());
    }

    /**
     * OAuth2 정보로 사용자를 찾거나 새로 생성하고, 데이터베이스로부터 완전한 정보를 다시 로드합니다.
     * @param attributes OAuth2 사용자 정보
     * @return DB에 저장/업데이트된 User 엔티티
     */
    private User saveOrUpdate(OAuthAttributes attributes) {
        User user = userMapper.findByEmail(attributes.getEmail());

        if (user != null) {
            // 기존 사용자는 이름만 업데이트
            user.setNickname(attributes.getName());
            userMapper.updateUser(user);
            return user;
        } else {
            // 새로운 사용자는 DB에 저장
            User newUser = attributes.toEntity();
            userMapper.insertUser(newUser);
            // DB에 저장 후, ID가 부여된 완전한 사용자 정보를 다시 조회하여 반환
            return userMapper.findByEmail(attributes.getEmail());
        }
    }
}
