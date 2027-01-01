package com.davidepinna.extracta.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthorizationFilter jwtAuthorizationFilter;

    // Spring inyectará automáticamente el filtro que creamos en el paso anterior
    public SecurityConfig(JwtAuthorizationFilter jwtAuthorizationFilter) {
        this.jwtAuthorizationFilter = jwtAuthorizationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Desactivamos CSRF porque nuestra API usa tokens (JWT) y no cookies/sesiones
                .csrf(AbstractHttpConfigurer::disable)

                // Forzamos a que la política de sesión sea STATELESS (sin estado)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // Configuración de los accesos (Las Reglas de Tráfico)
                .authorizeHttpRequests(auth -> auth
                        // 1. Permitimos que cualquiera pueda entrar a la web estática del frontend
                        .requestMatchers("/", "/index.html", "/static/**", "/favicon.ico").permitAll()

                        // 2. Permitimos que el endpoint para pedir el Token sea público
                        .requestMatchers("/api/auth/**").permitAll()

                        // 3. Cualquier otra petición (el CRUD de tareas) requiere estar autenticado con JWT
                        .anyRequest().authenticated()
                )

                // Le decimos a Spring que pase las peticiones por NUESTRO filtro JWT antes de su filtro estándar
                .addFilterBefore(jwtAuthorizationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}