package com.petsalud.backendpetsalud.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Entidad JPA que representa a cualquier persona con cuenta en el sistema (tabla "usuarios").
 * Un mismo modelo cubre a clientes, veterinarios (empleados) y administradores (gerentes);
 * lo que los diferencia es el campo "rol", que Spring Security usa para autorizar.
 * Lombok genera getters, setters, constructores y builder, por eso no se ven en el código.
 */
@Schema(description = "Usuario del sistema: cliente, veterinario o administrador")
@Relation(itemRelation = "usuario", collectionRelation = "usuarios") // nombres en las respuestas HAL
@Entity
@Table(name = "usuarios")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Usuario {

    // Clave primaria autogenerada por la base de datos (AUTO_INCREMENT en MySQL).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Schema(description = "Identificador del usuario", example = "2", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    // Email: es el "nombre de usuario" para iniciar sesión. Debe ser único y obligatorio.
    @Column(nullable = false, unique = true)
    @Schema(description = "Correo electrónico, usado para iniciar sesión", example = "carla@mail.cl")
    private String email;

    // Contraseña. Se guarda siempre como hash BCrypt (ver UsuarioServiceImpl).
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) // nunca se devuelve el hash en las respuestas
    @Column(nullable = false)
    @Schema(description = "Contraseña; solo se envía, nunca se devuelve", example = "Clave123!", accessMode = Schema.AccessMode.WRITE_ONLY)
    private String password;

    // Datos personales del perfil.
    @Schema(description = "Nombre", example = "Carla")
    private String nombre;

    @Schema(description = "Apellido", example = "Muñoz")
    private String apellido;

    @Schema(description = "Teléfono", example = "+56912345678")
    private String telefono;

    @Schema(description = "Dirección", example = "Av. Siempre Viva 742, Santiago")
    private String direccion;

    // Rol del usuario (CLIENTE, VETERINARIO o ADMIN). Se guarda como texto para que no cambie si se reordena el enum.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Schema(description = "Rol. En el registro público siempre queda como CLIENTE", example = "CLIENTE")
    private Rol rol;

    // Relaciones
    // Mascotas de las que es propietario (relación 1 a N). cascade ALL: las operaciones sobre el usuario se propagan.
    @JsonIgnore // relación inversa: se navega con los enlaces HATEOAS y evita JSON recursivo
    @OneToMany(mappedBy = "propietario", cascade = CascadeType.ALL)
    private List<Mascota> mascotas;

    // Compras realizadas por el usuario.
    @JsonIgnore // relación inversa: se navega con los enlaces HATEOAS y evita JSON recursivo
    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL)
    private List<Venta> ventas;

    // Puntos de fidelización acumulados.
    @JsonIgnore // relación inversa: se navega con los enlaces HATEOAS y evita JSON recursivo
    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL)
    private List<Recompensa> recompensas;

    // Notificaciones recibidas (promociones, recordatorios, eventos).
    @JsonIgnore // relación inversa: se navega con los enlaces HATEOAS y evita JSON recursivo
    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL)
    private List<Notificacion> notificaciones;
}