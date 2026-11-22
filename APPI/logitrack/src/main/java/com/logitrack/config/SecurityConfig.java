package com.logitrack.config;

import com.logitrack.exception.ErrorRespuesta;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JsonMapper jsonMapper;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    /**
     * CORS abierto: el frontend es independiente y puede abrirse desde cualquier equipo
     * (archivo local, Live Server, otro puerto). No se usan cookies entre origenes,
     * la autenticacion viaja en la cabecera Authorization, por eso se permite cualquier origen.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // Respuesta 401 en JSON (sin la ventana emergente de usuario y contraseña del navegador)
        AuthenticationEntryPoint noAutenticado = (req, res, e) ->
                escribir(req, res, 401, "No autenticado: inicia sesión en /auth/login");

        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/auth/login", "/auth/register").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.DELETE, "/bodegas/**", "/productos/**").hasRole("ADMIN")
                        .requestMatchers("/auditorias/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                // Acepta la cabecera "Authorization: Basic ..." ademas de la sesion (cookie).
                // Asi un frontend en otro equipo puede autenticarse en cada peticion.
                .httpBasic(basic -> basic.authenticationEntryPoint(noAutenticado))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(noAutenticado)
                        .accessDeniedHandler((req, res, e) ->
                                escribir(req, res, 403, "No tienes permisos para esta operación")))
                .logout(logout -> logout
                        .logoutUrl("/auth/logout")
                        .logoutSuccessHandler((req, res, auth) -> res.setStatus(HttpServletResponse.SC_OK)));
        return http.build();
    }

    private void escribir(HttpServletRequest req, HttpServletResponse res, int status, String mensaje)
            throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        ErrorRespuesta cuerpo = new ErrorRespuesta(
                LocalDateTime.now(), status, HttpStatus.valueOf(status).getReasonPhrase(),
                mensaje, req.getRequestURI(), null);
        res.getWriter().write(jsonMapper.writeValueAsString(cuerpo));
    }
}