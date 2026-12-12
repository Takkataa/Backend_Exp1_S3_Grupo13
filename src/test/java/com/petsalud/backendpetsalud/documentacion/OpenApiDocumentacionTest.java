package com.petsalud.backendpetsalud.documentacion;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.petsalud.backendpetsalud.support.SeguridadTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Valida el contrato OpenAPI que genera springdoc en /v3/api-docs y que muestra Swagger UI.
 *
 * Además, la prueba exportaElContratoOpenApi guarda el JSON en target/openapi/petsalud-openapi.json:
 * así se obtiene el archivo para importarlo en Postman sin tener que levantar la API ni MySQL.
 */
class OpenApiDocumentacionTest extends SeguridadTestBase {

    private static final Set<String> METODOS_HTTP = Set.of("get", "post", "put", "delete", "patch");

    @Autowired
    private ObjectMapper objectMapper;

    private JsonNode contrato() throws Exception {
        String json = get("/v3/api-docs", null)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return objectMapper.readTree(json);
    }

    @Test
    @DisplayName("/v3/api-docs es público y entrega un contrato OpenAPI 3 con datos de la API")
    void apiDocs_esPublico() throws Exception {
        get("/v3/api-docs", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi", startsWith("3.")))
                .andExpect(jsonPath("$.info.title").value("API Clínica Veterinaria PetSalud"))
                .andExpect(jsonPath("$.servers[0].url").value("http://localhost:8080"))
                .andExpect(jsonPath("$.externalDocs.url", endsWith("#readme")));
    }

    @Test
    @DisplayName("El contrato declara el esquema de seguridad JWT (bearer) y lo aplica por defecto")
    void apiDocs_declaraSeguridadJwt() throws Exception {
        get("/v3/api-docs", null)
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.security[0].bearerAuth").exists());
    }

    @Test
    @DisplayName("Login y registro figuran como públicos en el contrato (sin requisito de token)")
    void apiDocs_loginYRegistroSonPublicos() throws Exception {
        get("/v3/api-docs", null)
                .andExpect(jsonPath("$.paths['/api/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/usuarios/registro'].post.security").isEmpty());
    }

    @Test
    @DisplayName("Están documentadas las rutas que pide la actividad para las 6 entidades principales")
    void apiDocs_documentaRutasRequeridas() throws Exception {
        get("/v3/api-docs", null)
                // Rutas básicas del enunciado
                .andExpect(jsonPath("$.paths['/api/citas'].get").exists())
                .andExpect(jsonPath("$.paths['/api/citas'].post").exists())
                .andExpect(jsonPath("$.paths['/api/citas/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/ventas'].get").exists())
                .andExpect(jsonPath("$.paths['/api/expedientes'].get").exists())
                // Resto de las entidades principales
                .andExpect(jsonPath("$.paths['/api/mascotas'].get").exists())
                .andExpect(jsonPath("$.paths['/api/mascotas/{id}'].get").exists())
                .andExpect(jsonPath("$.paths['/api/productos'].get").exists())
                .andExpect(jsonPath("$.paths['/api/recompensas/{id}'].get").exists())
                // Las respuestas documentan los códigos de error de seguridad
                .andExpect(jsonPath("$.paths['/api/citas/{id}'].get.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/api/citas/{id}'].get.responses['403']").exists())
                .andExpect(jsonPath("$.paths['/api/citas/{id}'].get.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/api/citas'].post.responses['201']").exists());
    }

    @Test
    @DisplayName("Cada operación tiene resumen, descripción, grupo (tag) y respuestas documentadas")
    void apiDocs_todasLasOperacionesEstanDocumentadas() throws Exception {
        JsonNode paths = contrato().get("paths");
        List<String> sinDocumentar = new ArrayList<>();
        int operaciones = 0;

        Iterator<Map.Entry<String, JsonNode>> rutas = paths.fields();
        while (rutas.hasNext()) {
            Map.Entry<String, JsonNode> ruta = rutas.next();
            Iterator<Map.Entry<String, JsonNode>> metodos = ruta.getValue().fields();
            while (metodos.hasNext()) {
                Map.Entry<String, JsonNode> metodo = metodos.next();
                if (!METODOS_HTTP.contains(metodo.getKey())) {
                    continue;
                }
                operaciones++;
                JsonNode op = metodo.getValue();
                boolean documentada = op.hasNonNull("summary") && !op.get("summary").asText().isBlank()
                        && op.hasNonNull("description")
                        && op.has("tags") && op.get("tags").size() > 0
                        && op.has("responses") && op.get("responses").size() >= 2;
                if (!documentada) {
                    sinDocumentar.add(metodo.getKey().toUpperCase() + " " + ruta.getKey());
                }
            }
        }

        assertThat(operaciones).as("cantidad de operaciones documentadas").isGreaterThanOrEqualTo(45);
        assertThat(sinDocumentar).as("operaciones sin summary/description/tag/respuestas").isEmpty();
    }

    @Test
    @DisplayName("Las respuestas de las entidades principales incluyen el esquema de enlaces HATEOAS (_links)")
    void apiDocs_respuestasIncluyenEnlaces() throws Exception {
        JsonNode contrato = contrato();
        String esquemas = contrato.get("components").get("schemas").toString();

        assertThat(contrato.get("components").get("schemas").fieldNames())
                .toIterable()
                .anyMatch(nombre -> nombre.startsWith("EntityModel") && nombre.contains("Cita"))
                .anyMatch(nombre -> nombre.startsWith("CollectionModel") && nombre.contains("Cita"));
        assertThat(esquemas).contains("_links");
    }

    @Test
    @DisplayName("Swagger UI es accesible sin token y con una política de contenido que le permite funcionar")
    void swaggerUi_esAccesible() throws Exception {
        get("/swagger-ui.html", null).andExpect(status().is3xxRedirection());
        get("/swagger-ui/index.html", null)
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")));
    }

    @Test
    @DisplayName("Exporta el contrato a target/openapi/petsalud-openapi.json para importarlo en Postman")
    void exportaElContratoOpenApi() throws Exception {
        JsonNode contrato = contrato();
        Path destino = Path.of("target", "openapi", "petsalud-openapi.json");
        Files.createDirectories(destino.getParent());
        Files.writeString(destino,
                objectMapper.copy().enable(SerializationFeature.INDENT_OUTPUT).writeValueAsString(contrato),
                StandardCharsets.UTF_8);

        assertThat(destino).exists().isNotEmptyFile();
    }
}
