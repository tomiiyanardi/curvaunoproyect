package com.curvauno.curvaunoproyect.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .authorizeHttpRequests(auth -> auth
                        // Permitir explícitamente el método OPTIONS para el preflight de CORS
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // Endpoints Públicos
                        .requestMatchers("/api/auth/**").permitAll()

                        // Permitir GET a butacas y configuración para ver disponibilidad y torneos sin
                        // loguearse
                        .requestMatchers(HttpMethod.GET, "/api/butacas/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/butacas").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/configuracion/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/configuracion").permitAll()

                        .requestMatchers(HttpMethod.GET, "/api/promocion").permitAll()
                        .requestMatchers("/api/admin/**").hasAuthority("ADMIN")
                        .requestMatchers("/api/configuracion", "/api/configuracion/**", "/api/butacas", "/api/butacas/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/usuarios/paged").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/usuarios/{id}").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/usuarios/{id}/telefono").authenticated()
                        .requestMatchers("/api/usuarios", "/api/usuarios/**").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/reservas/crear").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/api/reservas/{id}/reprogramar").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/reservas/usuario/{id}").authenticated()
                        .requestMatchers("/api/reservas", "/api/reservas/**").hasAuthority("ADMIN")

                        // Todo lo demás requiere login
                        .anyRequest().authenticated())
                .sessionManagement(sess -> sess
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        http.headers(headers -> headers.frameOptions(frame -> frame.disable()));

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // 1. Orígenes permitidos (Localhost y Producción - Vercel / Dominios propios)
        configuration.setAllowedOrigins(Arrays.asList(
                "http://localhost:3000",
                "http://localhost:5173",
                "https://www.curvauno.ar",
                "https://curvauno.ar",
                "https://curva-uno-front.vercel.app"));

        // 2. Permitir TODOS los métodos HTTP (GET, POST, OPTIONS, etc.)
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "HEAD", "PATCH"));

        // 3. Permitir TODAS las cabeceras (Authorization, Content-Type, etc.)
        configuration.setAllowedHeaders(List.of("*"));

        // 4. Permitir credenciales (Cookies, Auth Headers para el JWT)
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
