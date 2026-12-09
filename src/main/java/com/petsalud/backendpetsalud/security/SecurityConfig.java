package com.petsalud.backendpetsalud.security;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.petsalud.backendpetsalud.security.jwt.JwtAuthenticationFilter;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

        private final JwtAuthenticationFilter jwtAuthFilter;
        private final UsuarioDetailsService usuarioDetailsService;
        @Value("${app.cors.allowed-origins}")
        private String[] allowedOrigins;

        @Bean
        @Order(1)
        public SecurityFilterChain documentacionFilterChain(HttpSecurity http) throws Exception {
                http
                                .securityMatcher("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**")
                                .csrf(csrf -> csrf.disable())
                                .headers(headers -> headers
                                                .contentSecurityPolicy(csp -> csp.policyDirectives(
                                                                "default-src 'self'; img-src 'self' data:; "
                                                                                + "style-src 'self' 'unsafe-inline'; frame-ancestors 'none'")))
                                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
                return http.build();
        }

        @Bean
        @Order(2)
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                http
                                .csrf(AbstractHttpConfigurer::disable)
                                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                                .headers(headers -> headers
                                                .contentSecurityPolicy(csp -> csp
                                                                .policyDirectives(
                                                                                "default-src 'none'; frame-ancestors 'none'"))
                                                .httpStrictTransportSecurity(hsts -> hsts
                                                                .includeSubDomains(true)
                                                                .maxAgeInSeconds(31536000)))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers("/error").permitAll()
                                                .requestMatchers("/api/auth/**").permitAll()
                                                // Solo ADMIN

                                                .requestMatchers("/api/usuarios/**").hasAuthority("ADMIN")
                                                .requestMatchers(HttpMethod.DELETE, "/api/**").hasAuthority("ADMIN")
                                                .requestMatchers(HttpMethod.POST, "/api/productos/**",
                                                                "/api/recompensas/**",
                                                                "/api/notificaciones/**")
                                                .hasAuthority("ADMIN")
                                                .requestMatchers(HttpMethod.PUT, "/api/productos/**")
                                                .hasAuthority("ADMIN")
                                                .requestMatchers(HttpMethod.GET, "/api/ventas",
                                                                "/api/productos/stock-bajo")
                                                .hasAuthority("ADMIN")

                                                // VETERINARIO y ADMIN
                                                .requestMatchers("/api/expedientes/**")
                                                .hasAnyAuthority("VETERINARIO", "ADMIN")
                                                .requestMatchers(HttpMethod.PUT, "/api/citas/*/estado")
                                                .hasAnyAuthority("VETERINARIO", "ADMIN")
                                                .requestMatchers(HttpMethod.GET, "/api/citas/veterinario/**",
                                                                "/api/citas/entre-fechas")
                                                .hasAnyAuthority("VETERINARIO", "ADMIN")

                                                // Todo lo demás: cualquier usuario autenticado
                                                .requestMatchers("/api/citas/**", "/api/mascotas/**",
                                                                "/api/notificaciones/**",
                                                                "/api/ventas/**", "/api/productos/**",
                                                                "/api/recompensas/**")
                                                .hasAnyAuthority("CLIENTE", "VETERINARIO", "ADMIN")

                                                .anyRequest().denyAll())
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .authenticationProvider(authenticationProvider())
                                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
                return http.build();
        }

        @Bean
        public AuthenticationProvider authenticationProvider() {
                DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
                authProvider.setUserDetailsService(usuarioDetailsService);
                authProvider.setPasswordEncoder(passwordEncoder());
                return authProvider;
        }

        @Bean
        public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
                return config.getAuthenticationManager();
        }

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration configuration = new CorsConfiguration();
                configuration.setAllowedOrigins(List.of(allowedOrigins));
                configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
                configuration.setAllowCredentials(false);

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/**", configuration);
                return source;
        }
}