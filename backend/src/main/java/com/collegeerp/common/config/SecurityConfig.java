package com.collegeerp.common.config;

import com.collegeerp.common.security.JwtAuthenticationFilter;
import com.collegeerp.common.security.RestAccessDeniedHandler;
import com.collegeerp.common.security.RestAuthenticationEntryPoint;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

        private final JwtAuthenticationFilter jwtAuthenticationFilter;
        private final RestAuthenticationEntryPoint authenticationEntryPoint;
        private final RestAccessDeniedHandler accessDeniedHandler;

        public SecurityConfig(
                        JwtAuthenticationFilter jwtAuthenticationFilter,
                        RestAuthenticationEntryPoint authenticationEntryPoint,
                        RestAccessDeniedHandler accessDeniedHandler) {
                this.jwtAuthenticationFilter = jwtAuthenticationFilter;
                this.authenticationEntryPoint = authenticationEntryPoint;
                this.accessDeniedHandler = accessDeniedHandler;
        }

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                return http
                                .csrf(AbstractHttpConfigurer::disable)
                                .httpBasic(AbstractHttpConfigurer::disable)
                                .formLogin(AbstractHttpConfigurer::disable)
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .exceptionHandling(ex -> ex
                                                .authenticationEntryPoint(authenticationEntryPoint)
                                                .accessDeniedHandler(accessDeniedHandler))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers(
                                                                "/api/v1/health",
                                                                "/api/v1/public/**",
                                                                "/api/v1/auth/otp/send",
                                                                "/api/v1/auth/otp/verify",
                                                                "/api/v1/auth/login",
                                                                "/api/v1/auth/super-admin/login",
                                                                "/api/v1/auth/refresh",
                                                                "/api/v1/auth/super-admin/refresh",
                                                                "/api/v1/auth/logout",
                                                                "/api/v1/auth/super-admin/logout",
                                                                "/actuator/health",
                                                                "/swagger-ui/**",
                                                                "/swagger-ui.html",
                                                                "/v3/api-docs/**",
                                                                "/error")
                                                .permitAll()
                                                .requestMatchers("/api/v1/super-admin/**").hasRole("SUPER_ADMIN")
                                                .requestMatchers(HttpMethod.GET,
                                                                "/api/v1/admin/programs/**",
                                                                "/api/v1/admin/departments/**",
                                                                "/api/v1/admin/batches/**",
                                                                "/api/v1/admin/semesters/**",
                                                                "/api/v1/admin/courses/**",
                                                                "/api/v1/admin/students/**",
                                                                "/api/v1/admin/staff/**",
                                                                "/api/v1/admin/timetable/**")
                                                .hasAnyRole("COLLEGE_ADMIN", "COE", "HOD", "FACULTY", "ACCOUNTS")
                                                .requestMatchers(HttpMethod.PUT, "/api/v1/admin/staff/**")
                                                .hasAnyRole("COLLEGE_ADMIN", "HOD")
                                                .requestMatchers(HttpMethod.PUT, "/api/v1/admin/timetable/**")
                                                .hasAnyRole("COLLEGE_ADMIN", "HOD", "FACULTY")
                                                .requestMatchers(HttpMethod.DELETE, "/api/v1/admin/timetable/**")
                                                .hasAnyRole("COLLEGE_ADMIN", "HOD", "FACULTY")
                                                .requestMatchers("/api/v1/admin/placements/**")
                                                .hasAnyRole("COLLEGE_ADMIN", "HOD", "FACULTY")
                                                .requestMatchers("/api/v1/admin/**").hasRole("COLLEGE_ADMIN")
                                                .requestMatchers("/api/v1/coe/**").hasAnyRole("COE", "COLLEGE_ADMIN")
                                                .requestMatchers("/api/v1/hod/**").hasAnyRole("HOD", "COLLEGE_ADMIN")
                                                .requestMatchers("/api/v1/faculty/**")
                                                .hasAnyRole("FACULTY", "HOD", "COLLEGE_ADMIN")
                                                .requestMatchers(HttpMethod.GET, "/api/v1/accounts/**")
                                                .hasAnyRole("ACCOUNTS", "COLLEGE_ADMIN")
                                                .requestMatchers("/api/v1/accounts/**")
                                                .hasRole("ACCOUNTS")
                                                .requestMatchers("/api/v1/staff/**")
                                                .hasAnyRole("COLLEGE_ADMIN", "COE", "HOD", "FACULTY", "ACCOUNTS")
                                                .requestMatchers("/api/v1/parent/**").hasRole("PARENT")
                                                .anyRequest().authenticated())
                                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                                .build();
        }
}