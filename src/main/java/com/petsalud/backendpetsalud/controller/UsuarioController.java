package com.petsalud.backendpetsalud.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.service.UsuarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoints REST de usuarios (/api/usuarios).
 * La autorización se define con @PreAuthorize sobre cada método (requiere @EnableMethodSecurity en SecurityConfig).
 */
@Tag(name = "Usuarios")
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    // Servicio con la lógica de negocio.
    @Autowired
    private UsuarioService usuarioService;

    // Solo el gerente (ADMIN) puede crear cuentas de empleados (VETERINARIO) u otros ADMIN.
    @Operation(summary = "Crear una cuenta interna",
            description = "Crea cuentas de VETERINARIO o ADMIN. Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cuenta creada"),
            @ApiResponse(responseCode = "400", description = "Falta el rol o el email ya existe", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/interno")
    public ResponseEntity<Usuario> crearUsuarioInterno(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Datos de la cuenta",
                    content = @Content(examples = @ExampleObject(name = "Veterinario", value = "{\"email\": \"vet@petsalud.cl\", \"password\": \"Clave123!\", \"nombre\": \"Victor\", \"rol\": \"VETERINARIO\"}")))
            @RequestBody Usuario usuario) {
        return ResponseEntity.ok(usuarioService.crearUsuarioInterno(usuario));
    }

    /**
     * POST /api/usuarios/registro
     * Registro público de clientes. Sin autenticación (permitAll). El rol siempre queda como CLIENTE.
     */
    @Operation(summary = "Registrarse como cliente",
            description = "Registro público. El rol siempre queda como CLIENTE y la contraseña se guarda cifrada (BCrypt). Endpoint público.")
    @SecurityRequirements // público: no requiere token
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cliente registrado (la respuesta no incluye la contraseña)"),
            @ApiResponse(responseCode = "400", description = "El email ya está registrado", content = @Content)
    })
    @PreAuthorize("permitAll()")
    @PostMapping("/registro")
    public ResponseEntity<Usuario> registrarUsuario(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Datos del cliente",
                    content = @Content(examples = @ExampleObject(name = "Cliente", value = "{\"email\": \"carla@mail.cl\", \"password\": \"Clave123!\", \"nombre\": \"Carla\", \"apellido\": \"Muñoz\", \"telefono\": \"+56912345678\"}")))
            @RequestBody Usuario usuario) {
        Usuario nuevoUsuario = usuarioService.registrarUsuario(usuario);
        return ResponseEntity.ok(nuevoUsuario);
    }

    /**
     * GET /api/usuarios/{id}
     * Seguridad: ADMIN, o el propio usuario consultando su perfil.
     */
    @Operation(summary = "Obtener un perfil",
            description = "Datos de un usuario. Roles: ADMIN o el propio usuario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Usuario encontrado"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Intenta ver el perfil de otra persona", content = @Content),
            @ApiResponse(responseCode = "404", description = "El usuario no existe", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN') or @authz.esUsuario(#id)")
    @GetMapping("/{id}")
    public ResponseEntity<Usuario> obtenerUsuarioPorId(@Parameter(description = "Id del usuario", example = "3") @PathVariable Long id) {
        return usuarioService.obtenerUsuarioPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * PUT /api/usuarios/{id}
     * Seguridad: ADMIN, o el propio usuario editando su perfil.
     */
    @Operation(summary = "Actualizar un perfil",
            description = "Modifica nombre, apellido, teléfono o dirección. Roles: ADMIN o el propio usuario.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil actualizado"),
            @ApiResponse(responseCode = "400", description = "El usuario no existe", content = @Content),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Intenta editar el perfil de otra persona", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN') or @authz.esUsuario(#id)")
    @PutMapping("/{id}")
    public ResponseEntity<Usuario> actualizarUsuario(@Parameter(description = "Id del usuario", example = "3") @PathVariable Long id, @RequestBody Usuario usuario) {
        Usuario usuarioActualizado = usuarioService.actualizarUsuario(id, usuario);
        return ResponseEntity.ok(usuarioActualizado);
    }

    /**
     * DELETE /api/usuarios/{id}
     * Seguridad: solo ADMIN.
     */
    @Operation(summary = "Eliminar un usuario",
            description = "Elimina la cuenta y, en cascada, sus mascotas, ventas, recompensas y notificaciones. Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Usuario eliminado"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarUsuario(@Parameter(description = "Id del usuario", example = "3") @PathVariable Long id) {
        usuarioService.eliminarUsuario(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * GET /api/usuarios
     * Seguridad: solo ADMIN (los datos personales de todos los clientes son sensibles).
     */
    @Operation(summary = "Listar usuarios",
            description = "Todos los usuarios del sistema. Rol: ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de usuarios"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "El rol no tiene permiso", content = @Content)
    })
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<Usuario>> listarUsuarios() {
        List<Usuario> usuarios = usuarioService.listarUsuarios();
        return ResponseEntity.ok(usuarios);
    }
}
