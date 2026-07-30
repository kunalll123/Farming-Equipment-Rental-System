package com.farm.equipmentrental.service;

import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.enums.Role;
import com.farm.equipmentrental.repository.UserRepository;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public CustomOAuth2UserService(UserRepository userRepository,
            @Lazy PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauth2User = super.loadUser(userRequest);
        Map<String, Object> attrs = oauth2User.getAttributes();

        String email = (String) attrs.get("email");
        String name = (String) attrs.get("name");

        if (email == null || email.isEmpty()) {
            throw new OAuth2AuthenticationException("Email not provided by OAuth2 provider");
        }

        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            User newUser = new User();
            String username = (name != null && name.length() >= 3)
                    ? name.replaceAll("\\s+", "_")
                    : email.split("@")[0];

            if (username.length() < 3) {
                username = username + "_user";
            }

            newUser.setUsername(username);
            newUser.setEmail(email);
            // Assign dummy encoded password
            newUser.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
            // Placeholder phone
            newUser.setPhone("0000000000");
            newUser.setRole(Role.USER);
            newUser.setEnabled(true);

            user = userRepository.save(newUser);
        } else {
            if (user.getPassword() == null || user.getPassword().isEmpty()) {
                user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
            }
            if (user.getPhone() == null || user.getPhone().isBlank()) {
                user.setPhone("0000000000");
            }
            userRepository.save(user);
        }

        return new DefaultOAuth2User(
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())),
                attrs,
                "email");
    }
}
