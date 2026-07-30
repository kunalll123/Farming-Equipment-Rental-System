package com.farm.equipmentrental.config;

import com.farm.equipmentrental.security.OAuth2AuthenticationSuccessHandler;
import com.farm.equipmentrental.service.CustomOAuth2UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

        private final CustomOAuth2UserService customOAuth2UserService;
        private final OAuth2AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler;

        public SecurityConfig(CustomOAuth2UserService customOAuth2UserService,
                        OAuth2AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler) {
                this.customOAuth2UserService = customOAuth2UserService;
                this.oAuth2AuthenticationSuccessHandler = oAuth2AuthenticationSuccessHandler;
        }

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                http
                                .authorizeHttpRequests(auth -> auth
                                                // ✅ Public pages
                                                .requestMatchers("/", "/about", "/register", "/login", "/oauth2/**",
                                                                "/css/**", "/js/**", "/images/**", "/uploads/**",
                                                                "/error")
                                                .permitAll()

                                                // ✅ Equipment detail now requires login
                                                .requestMatchers("/equipment/**").authenticated()

                                                // ✅ Admin-only routes
                                                .requestMatchers("/admin/**").hasRole("ADMIN")

                                                // ✅ User-only routes
                                                .requestMatchers("/user/**", "/payment/**", "/api/notifications/**")
                                                .hasRole("USER")

                                                // Catch-all
                                                .anyRequest().authenticated())
                                .formLogin(form -> form
                                                .loginPage("/login")
                                                .successHandler((request, response, authentication) -> {
                                                        boolean isAdmin = authentication.getAuthorities().stream()
                                                                        .anyMatch(a -> a.getAuthority()
                                                                                        .equals("ROLE_ADMIN"));
                                                        response.sendRedirect(isAdmin ? "/admin/dashboard"
                                                                        : "/user/dashboard");
                                                })
                                                .failureUrl("/login?error=true")
                                                .permitAll())
                                .oauth2Login(oauth2 -> oauth2
                                                .loginPage("/login")
                                                .userInfoEndpoint(userInfo -> userInfo
                                                                .userService(customOAuth2UserService))
                                                .successHandler(oAuth2AuthenticationSuccessHandler))
                                .logout(logout -> logout
                                                .logoutUrl("/logout")
                                                .invalidateHttpSession(true)
                                                .clearAuthentication(true)
                                                .deleteCookies("JSESSIONID")
                                                .logoutSuccessUrl("/login?logout")
                                                .permitAll())
                                .exceptionHandling(ex -> ex
                                                .accessDeniedPage("/access-denied"))
                                .csrf(csrf -> csrf.disable());

                return http.build();
        }
}
