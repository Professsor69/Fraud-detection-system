package com.example.fraud.config;

import com.example.fraud.service.AuditLogService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final AuditLogService auditLogService;

    public SecurityConfig(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Bean
    public static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/index.html", "/assets/**", "/css/**", "/js/**", "/api/auth/**", "/api/health").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers("/admin/**", "/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/user/**", "/api/transactions/**", "/api/dashboard/**").hasAnyRole("USER", "ADMIN")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/")
                        .loginProcessingUrl("/api/auth/login")
                        .successHandler((request, response, authentication) -> {
                            String role = authentication.getAuthorities().stream()
                                    .findFirst().map(Object::toString).orElse("ROLE_USER");
                            auditLogService.record(
                                    authentication.getName(),
                                    role,
                                    "USER_LOGIN",
                                    "SESSION",
                                    authentication.getName(),
                                    "Successful authentication",
                                    request.getRemoteAddr()
                            );
                            response.setStatus(200);
                        })
                        .failureHandler((request, response, exception) -> {
                            String attempted = request.getParameter("username");
                            auditLogService.record(
                                    attempted != null ? attempted : "unknown",
                                    "ANONYMOUS",
                                    "LOGIN_FAILED",
                                    "SESSION",
                                    attempted != null ? attempted : "unknown",
                                    "Invalid credentials",
                                    request.getRemoteAddr()
                            );
                            response.sendError(401, "Invalid credentials");
                        })
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutRequestMatcher(new AntPathRequestMatcher("/api/auth/logout", "POST"))
                        .logoutSuccessHandler((request, response, authentication) -> {
                            if (authentication != null) {
                                auditLogService.record(
                                        authentication.getName(),
                                        "USER",
                                        "USER_LOGOUT",
                                        "SESSION",
                                        authentication.getName(),
                                        "Session terminated",
                                        request.getRemoteAddr()
                                );
                            }
                            response.setStatus(200);
                        })
                        .permitAll()
                )
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }
}
