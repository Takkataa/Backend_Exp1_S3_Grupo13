package com.petsalud.backendpetsalud.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Configuración central de Spring Security: define qué rutas son públicas, cómo se autentica
 * (JWT sin sesiones), el cifrado de contraseñas y el filtro que valida los tokens.
 */
// @EnableMethodSecurity activa @PreAuthorize en los controladores.
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // habilita @PreAuthorize en los controladores
public class SecurityConfig {

    private final UsuarioDetailsService usuarioDetailsService;
    private final JwtUtil jwtUtil;
    private final SecurityAuditLogger auditoria;

    public SecurityConfig(UsuarioDetailsService usuarioDetailsService, JwtUtil jwtUtil,
                          SecurityAuditLogger auditoria) {
        this.usuarioDetailsService = usuarioDetailsService;
        this.jwtUtil = jwtUtil;
        this.auditoria = auditoria;
    }

    /** Rutas de la documentación OpenAPI: el contrato JSON y la interfaz Swagger UI. */
    public static final String[] RUTAS_DOCUMENTACION = {
            "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml",
            "/swagger-ui.html", "/swagger-ui/**"
    };

    /**
     * Cadena exclusiva para la documentación (se evalúa primero, @Order(1)).
     * - Es pública: el contrato no expone datos, y Postman debe poder importarlo sin token.
     *   Probar los endpoints desde Swagger UI sigue exigiendo el JWT (botón "Authorize").
     * - Usa una CSP menos estricta que la API, porque Swagger UI es una página web que necesita
     *   cargar sus propios scripts, estilos e íconos. Sigue prohibiendo contenido de otros dominios.
     */
    @Bean
    @Order(1)
    public SecurityFilterChain documentacionFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher(RUTAS_DOCUMENTACION)
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                "default-src 'self'; img-src 'self' data:; font-src 'self' data:; style-src 'self' 'unsafe-inline'; "
                                        + "frame-ancestors 'none'")));
        return http.build();
    }

    // Cadena de filtros de seguridad de la API: se ejecuta en todas las demás solicitudes HTTP.
    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // Filtro propio que lee y valida el token JWT.
        JwtAuthenticationFilter jwtFilter = new JwtAuthenticationFilter(jwtUtil, usuarioDetailsService);
        // Respuestas estándar de Spring para 401 y 403 (las mismas que se usaban antes).
        HttpStatusEntryPoint respuesta401 = new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED);
        AccessDeniedHandlerImpl respuesta403 = new AccessDeniedHandlerImpl();

        http
                // API stateless: el token viaja en el header Authorization (no en cookies),
                // por lo que el navegador no lo adjunta automaticamente y no hay riesgo CSRF.
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        // Rutas públicas: registro y login. Todo lo demás exige autenticación.
                        .requestMatchers("/api/usuarios/registro", "/api/login").permitAll()
                        // /error es la ruta interna a la que Spring redirige cuando una respuesta es 403/500.
                        // Si no se permite, un 403 (sin permiso) se convierte en 401 y los errores pierden su código real.
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated()
                )
                // STATELESS: el servidor no guarda sesión; cada solicitud debe traer su token.
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                // Se desactivan Basic Auth y formulario: la única vía de autenticación es el JWT.
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                // Sin token o token invalido -> 401; rol insuficiente -> 403.
                // Antes de responder, cada caso queda registrado en el log (monitoreo de seguridad).
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            auditoria.noAutenticado(request);
                            respuesta401.commence(request, response, authException);
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            auditoria.accesoDenegado(request);
                            respuesta403.handle(request, response, accessDeniedException);
                        })
                )
                // Cabeceras para mitigar XSS / clickjacking en las respuestas de la API
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp
                                .policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                )
                // El filtro JWT se ejecuta antes del filtro estándar de usuario/contraseña.
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // Codificador BCrypt: aplica sal aleatoria y es lento a propósito, lo que dificulta ataques de fuerza bruta.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Gestor de autenticación que usa AuthController para validar email y contraseña.
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
