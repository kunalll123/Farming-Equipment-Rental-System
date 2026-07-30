package com.farm.equipmentrental.security;

import com.farm.equipmentrental.entity.User;
import com.farm.equipmentrental.enums.Role;
import com.farm.equipmentrental.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class OAuth2AuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public OAuth2AuthenticationSuccessHandler(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
            Authentication authentication) throws IOException, ServletException {

        if (!(authentication instanceof OAuth2AuthenticationToken)) {
            response.sendRedirect("/");
            return;
        }

        OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
        String email = (String) oauthToken.getPrincipal().getAttributes().get("email");
        String name = (String) oauthToken.getPrincipal().getAttributes().get("name");

        if (email == null) {
            response.sendRedirect("/login?error=oauth_no_email");
            return;
        }

        // 🔑 Find or auto-create user
        User user = userRepository.findByEmail(email).orElseGet(() -> {
            User newUser = new User();
            String username = (name != null && name.length() >= 3)
                    ? name.replaceAll("\\s+", "_")
                    : email.split("@")[0];

            if (username.length() < 3) {
                username = username + "_user";
            }

            newUser.setUsername(username);
            newUser.setEmail(email);
            newUser.setPassword(passwordEncoder.encode(UUID.randomUUID().toString())); // dummy password
            newUser.setPhone("0000000000"); // placeholder phone
            newUser.setRole(Role.USER);
            newUser.setEnabled(true);

            return userRepository.save(newUser);
        });

        // Make sure role is never null
        Role role = (user.getRole() != null) ? user.getRole() : Role.USER;
        String roleName = "ROLE_" + role.name();

        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority(roleName));

        // Create UserDetails for security context
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername() != null ? user.getUsername() : user.getEmail())
                .password(user.getPassword())
                .authorities(authorities)
                .build();

        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(userDetails, null,
                userDetails.getAuthorities());

        SecurityContextHolder.getContext().setAuthentication(auth);

        // Redirect based on role
        if (role == Role.ADMIN) {
            response.sendRedirect("/admin/dashboard");
        } else {
            response.sendRedirect("/user/dashboard");
        }
    }
}
