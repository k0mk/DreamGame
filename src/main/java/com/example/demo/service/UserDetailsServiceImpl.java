package com.example.demo.service;

import com.example.demo.dao.UserMapper;
import com.example.demo.dto.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserMapper userMapper;

    public UserDetailsServiceImpl(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userMapper.findByEmail(username);
        if (user == null) {
            throw new UsernameNotFoundException("사용자를 찾을 수 없습니다: " + username);
        }

        // OAuth 사용자가 폼 로그인을 시도하는 경우를 방지할 수 있지만,
        // 이 로직은 AuthenticationProvider에서 처리하는 것이 더 적절합니다.
        // UserDetailsService는 사용자 정보를 로드하는 책임만 가집니다.
        // if (user.getOauthProvider() != null) {
        //     throw new UsernameNotFoundException("소셜 로그인 계정입니다.");
        // }

        return user;
    }
}
