package com.petsalud.backendpetsalud.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Datos generales del contrato OpenAPI (OAS 3) que publica springdoc en /v3/api-docs
 * y que muestra Swagger UI en /swagger-ui.html.
 *
 * - Info: título, versión y descripción de la API.
 * - Server: URL base que usan Swagger UI y Postman al importar el JSON.
 * - bearerAuth: esquema de seguridad JWT. Se aplica a todos los endpoints por defecto; los públicos
 *   (login y registro) lo anulan con @SecurityRequirements() en su controlador.
 * - Tags: grupos de endpoints, en el orden en que aparecen en Swagger UI.
 * - ExternalDocs: enlace al README del repositorio con la guía de instalación y pruebas.
 * - Versión: se sigue el Versionado Semántico (Semantic Versioning): MAJOR.MINOR.PATCH. 3.0.0 corresponde a la Experiencia 3.
 */
@Configuration
public class OpenApiConfig {

    /** Nombre del esquema de seguridad; lo referencian las anotaciones de los controladores. */
    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI petSaludOpenApi(
            @Value("${app.openapi.server-url:http://localhost:8080}") String serverUrl,
            @Value("${app.openapi.version:3.0.0}") String version) {
        return new OpenAPI()
                .info(new Info()
                        .title("API Clínica Veterinaria PetSalud")
                        .version(version)
                        .description("""
                                Backend REST de la Clínica PetSalud: mascotas, citas, expedientes médicos, \
                                productos, ventas, recompensas y notificaciones.

                                **Autenticación:** inicie sesión en `POST /api/login`, copie el `token` de la \
                                respuesta y péguelo en el botón **Authorize**. Todos los endpoints, salvo el login \
                                y el registro de clientes, requieren el token JWT.

                                **HATEOAS:** las respuestas de mascotas, citas, expedientes, productos, ventas y \
                                recompensas incluyen `_links` con las URLs de los recursos relacionados y de las \
                                acciones disponibles (formato HAL).""")
                        .contact(new Contact()
                                .name("Grupo 13 - Desarrollo Backend II (PBY2202)")
                                .url("https://github.com/Takkataa/Backend_Exp1_S3_Grupo13"))
                        .license(new License().name("Uso académico - Duoc UC")))
                .externalDocs(new ExternalDocumentation()
                        .description("README del proyecto: instalación, Docker y pruebas")
                        .url("https://github.com/Takkataa/Backend_Exp1_S3_Grupo13#readme"))
                .servers(List.of(new Server().url(serverUrl).description("Servidor de la API")))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                                .name(BEARER_AUTH)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Token obtenido en POST /api/login (sin la palabra 'Bearer').")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH))
                .tags(List.of(
                        new Tag().name("Autenticación").description("Inicio de sesión y obtención del token JWT"),
                        new Tag().name("Usuarios").description("Registro de clientes y gestión de cuentas"),
                        new Tag().name("Mascotas").description("Perfiles de mascotas y su propietario"),
                        new Tag().name("Citas").description("Agendamiento y seguimiento de citas veterinarias"),
                        new Tag().name("Expedientes médicos").description("Diagnósticos, tratamientos y observaciones"),
                        new Tag().name("Productos").description("Catálogo e inventario de productos"),
                        new Tag().name("Ventas").description("Registro de ventas y productos asociados"),
                        new Tag().name("Recompensas").description("Puntos de fidelización de los clientes"),
                        new Tag().name("Notificaciones").description("Recordatorios y avisos a los usuarios"),
                        new Tag().name("Pedidos a proveedor").description("Reposición automática cuando el stock baja del umbral"),
                        new Tag().name("Reportes").description("Productos más vendidos y tendencias de compra")));
    }
}
