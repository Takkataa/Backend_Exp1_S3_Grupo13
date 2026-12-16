package com.petsalud.backendpetsalud.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.petsalud.backendpetsalud.dto.LoginRequest;
import com.petsalud.backendpetsalud.dto.LoginResponse;
import com.petsalud.backendpetsalud.security.JwtUtil;
import com.petsalud.backendpetsalud.security.SecurityAuditLogger;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint de inicio de sesión. Es público (ver SecurityConfig).
 */
@Tag(name = "Autenticación")
@RestController
@RequestMapping("/api")
public class AuthController {

    // Valida las credenciales contra la base de datos usando BCrypt.
    @Autowired
    private AuthenticationManager authenticationManager;

    // Genera el token tras un login exitoso.
    @Autowired
    private JwtUtil jwtUtil;

    // Registra en el log los logins exitosos y fallidos (monitoreo de seguridad).
    @Autowired
    private SecurityAuditLogger auditoria;

    /**
     * POST /api/login
     * Recibe email y contraseña; si son correctos devuelve un token JWT.
     */
    @Operation(summary = "Iniciar sesión",
            description = "Valida email y contraseña y devuelve un token JWT válido por 1 hora. "
                    + "Copie el token en el botón Authorize para probar los demás endpoints. Endpoint público.")
    @SecurityRequirements // público: no requiere token
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Credenciales correctas",
                    content = @Content(schema = @Schema(implementation = LoginResponse.class))),
            @ApiResponse(responseCode = "401", description = "Credenciales inválidas (mismo mensaje para email o contraseña)",
                    content = @Content(examples = @ExampleObject(value = "Credenciales invalidas")))
    })
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Credenciales del usuario",
                    content = @Content(examples = @ExampleObject(name = "Cliente",
                            value = "{\"email\": \"carla@mail.cl\", \"password\": \"Clave123!\"}")))
            @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        try {
            // Si las credenciales son inválidas, authenticate() lanza AuthenticationException.
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password()));
            UserDetails user = (UserDetails) auth.getPrincipal();
            // Credenciales correctas: se emite el token.
            String token = jwtUtil.generateToken(user);
            String rol = user.getAuthorities().iterator().next().getAuthority();
            auditoria.loginExitoso(user.getUsername(), httpRequest);
            return ResponseEntity.ok(new LoginResponse(token, "Bearer", user.getUsername(), rol,
                    jwtUtil.getExpirationMs()));
        } catch (AuthenticationException e) {
            // Queda registrado (sin la contraseña) para detectar intentos de fuerza bruta.
            auditoria.loginFallido(request.email(), httpRequest);
            // Mensaje genérico: no revela si falló el email o la contraseña, para no dar pistas a un atacante.
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciales invalidas");
        }
    }
}
