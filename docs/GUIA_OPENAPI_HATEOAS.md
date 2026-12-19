# Guía semana 8: OpenAPI, Swagger UI y HATEOAS

Esta guía explica qué se implementó en el código y cómo probarlo para las evidencias del informe.

## 1. Qué se implementó

| Elemento | Dónde | Para qué |
|---|---|---|
| `springdoc-openapi-starter-webmvc-ui` 2.6.0 | `pom.xml` | Genera el contrato OpenAPI 3 y Swagger UI a partir de las anotaciones |
| `spring-boot-starter-hateoas` | `pom.xml` | `EntityModel`, `CollectionModel` y enlaces `_links` en formato HAL |
| `OpenApiConfig` | `config/` | Título, versión, descripción, servidor, grupos (tags) y esquema de seguridad JWT `bearerAuth` |
| Anotaciones `@Tag`, `@Operation`, `@ApiResponses`, `@Parameter` y ejemplos | Los 9 controladores | Cada uno de los 47 endpoints tiene resumen, descripción, roles permitidos, parámetros con ejemplo y códigos de respuesta (200/201/204/400/401/403/404) |
| `@Schema` con ejemplos | Entidades | Swagger UI muestra modelos con valores de ejemplo; los campos que asigna el servidor (id, fecha, total) aparecen como solo lectura |
| 9 ensambladores `*ModelAssembler` | `hateoas/` | Agregan los enlaces de Mascota, Cita, Expediente, Producto, Venta, Recompensa, Pedido a proveedor, Usuario y Notificación |
| Endpoints nuevos | `GET /api/citas`, `GET /api/expedientes`, `GET /api/mascotas` | Rutas básicas que pide el enunciado (listar todas) |
| `POST` → **201 Created** + cabecera `Location` | 6 controladores | Respuesta REST estándar al crear un recurso |
| `ManejadorGlobalErrores` | `controller/` | Los errores de datos responden **400** y los conflictos **409**, con `application/problem+json`, en lugar de 500 |
| `@JsonIgnore` en relaciones inversas | `Usuario`, `Mascota` | Evita el JSON recursivo (usuario → mascotas → usuario…); esas relaciones ahora se recorren con enlaces |
| Cadena de seguridad para la documentación | `SecurityConfig` | `/swagger-ui/**` y `/v3/api-docs/**` son públicos y tienen una CSP compatible con Swagger UI. El resto de la API sigue igual |

**No cambió:** la autenticación JWT, los roles, las reglas `@PreAuthorize`, el monitoreo ni la lógica de negocio. Las 118 pruebas anteriores siguen vigentes; solo dos se ajustaron al nuevo comportamiento: el `POST` de productos ahora responde 201 y el email duplicado responde 400.

## 2. Levantar la API y abrir Swagger UI

```bash
docker compose up -d --build        # reconstruye la imagen con las dependencias nuevas
docker compose logs -f app          # esperar "Started BackendpetsaludApplication"
```

1. Abrir **http://localhost:8080/swagger-ui.html** (o la IP del servidor en lugar de `localhost`).
2. En **Autenticación → POST /api/login → Try it out**, escribir el email y la contraseña del admin y presionar **Execute**.
3. Copiar el valor de `token` (sin comillas).
4. Presionar **Authorize** (arriba a la derecha), pegar el token y aceptar. Desde ahí, cada "Try it out" envía el token.

> Si Swagger muestra la URL `http://localhost:8080` y la API está en otra máquina, se puede cambiar con la variable `OPENAPI_SERVER_URL` (por ejemplo, `OPENAPI_SERVER_URL=http://192.168.1.32:8080` en el `.env`).

## 3. Qué probar en cada entidad

Orden sugerido para tener datos: crear un producto, una mascota, una cita, un expediente, una venta y una recompensa, y luego consultarlos.

| Entidad | Probar | Enlaces que deben aparecer en `_links` |
|---|---|---|
| **Mascota** | `POST /api/mascotas/propietario/{id}` y `GET /api/mascotas/{id}` | `self`, `mascotas`, `propietario`, `mascotas-propietario`, `citas`, `expedientes`, `agendar-cita` |
| **Cita** | `POST /api/citas` (201 + Location), `GET /api/citas`, `GET /api/citas/{id}` | `self`, `citas`, `mascota`, `expedientes`, `citas-mascota`, `agenda-veterinario` y, **solo si está Agendada**, `actualizar-estado` y `cancelar` |
| **Expediente** | `POST /api/expedientes`, `GET /api/expedientes`, `GET /api/expedientes/{id}` | `self`, `expedientes`, `mascota`, `historial-mascota`, `citas-mascota` |
| **Producto** | `POST /api/productos`, `GET /api/productos/{id}` | `self`, `productos`, `actualizar-producto`, `misma-categoria` |
| **Venta** | `POST /api/ventas?usuarioId=` con `[idProducto]`, `GET /api/ventas` (admin) | `self`, `cliente`, `ventas-cliente`, `recompensas-cliente`, un `productos` por cada producto vendido |
| **Recompensa** | `POST /api/recompensas/usuario/{id}`, `GET /api/recompensas/{id}` | `self`, `usuario`, `recompensas-usuario`, `compras-usuario` |
| **Usuario** | `GET /api/usuarios/{id}`, `GET /api/usuarios` (admin) | `self`, `usuarios`, `actualizar`, `notificaciones`; si es CLIENTE, además `mascotas`, `compras` y `recompensas`; si es VETERINARIO, `agenda` |
| **Notificación** | `GET /api/notificaciones/{id}`, `GET /api/notificaciones/usuario/{id}` | `self`, `notificaciones`, `no-leidas`, `usuario` y, **solo mientras no se ha leído**, `marcar-leida` |
| **Pedido a proveedor** | `GET /api/pedidos-proveedor/{id}`, `PUT /api/pedidos-proveedor/{id}/recibir` | `self`, `pedidos`, `producto` y, solo mientras está Pendiente, `recibir` |
| **Reporte de más vendidos** | `GET /api/reportes/productos-mas-vendidos` | cada fila: `producto`; la colección: `self`, `productos` |

Además:

- Los listados devuelven los elementos dentro de `_embedded` (por ejemplo, `_embedded.citas`) y un `_links.self`. Los listados de productos, citas y expedientes también traen `crear-producto`, `crear-cita` y `crear-expediente` (un `POST` a la misma URL), como en la Tabla 1 de la guía de la semana 8.
- Los enlaces de acción indican a dónde enviar la solicitud: `actualizar-estado` es un `PUT` al que se agrega `?estado=Completada`, `cancelar` es un `DELETE`, `actualizar-producto` es un `PUT` (solo ADMIN) y `agendar-cita` es un `POST` al que se agregan `veterinarioId`, `fechaHora` y `motivo`.
- Los enlaces no saltan la seguridad: seguir un enlace a un recurso sin permiso responde 403, igual que antes.

**Errores (para evidenciar la mejora):**

- `POST /api/citas` con `mascotaId=999999` responde **400** con `"detail": "Mascota no encontrada"`.
- `POST /api/citas` con `fechaHora=15-12-2026` responde **400** con el título `"Fecha inválida"`.
- Sin token: **401**. Con un rol sin permiso: **403**.

**Reglas de negocio (retroalimentación de la Sumativa 2):**

- `DELETE /api/citas/{id}` responde **200** con la cita en estado `Cancelada`; la cita no se borra y su respuesta ya no trae `cancelar` ni `actualizar-estado`. Es un buen ejemplo de HATEOAS: el estado decide qué acciones se ofrecen.
- Cancelar otra vez la misma cita, o cancelar una `Completada`, responde **409**.
- `PUT /api/citas/{id}/estado?estado=Terminada` responde **400** con los estados permitidos.
- Agendar al mismo veterinario a la misma fecha y hora responde **409**. Si la primera cita se cancela, el horario queda libre.
- `POST /api/expedientes` con `"diagnostico": ""` responde **400** con `"errores": {"diagnostico": "El diagnóstico es obligatorio"}`.

## 4. Relación con las guías de aprendizaje (semanas 7 y 8)

| Lo que pide la guía | Dónde está en el proyecto |
|---|---|
| S7: elementos clave de OAS (`info`, `servers`, `security`, `paths`, `tags`, `externalDocs`, `components`) | `config/OpenApiConfig.java` (info, servers, security, tags, externalDocs) y anotaciones de controladores y entidades (paths y `components.schemas`) |
| S7: dependencia `springdoc-openapi-starter-webmvc-ui` | `pom.xml` (versión 2.6.0, compatible con Spring Boot 3.3) |
| S7: `@Operation`, `@ApiResponses`, `@Parameter` en cada método | Los 9 controladores; además `@RequestBody` con ejemplos y `@Schema` en las entidades |
| S7: formato de endpoint (nombre, método y ruta, objetivo, parámetros, códigos, ejemplos) | `summary`, `description`, `@Parameter(example)`, `@ApiResponses` y `@ExampleObject` |
| S7: Swagger UI en `/swagger-ui.html` y JSON en `/v3/api-docs` | Igual en el proyecto, y abiertos sin token |
| S7: Versionado Semántico (Semantic Versioning), formato `MAJOR.MINOR.PATCH` | `info.version = 3.0.0`. Las rutas no llevan `/v1` porque ya están en uso por el equipo y por las pruebas; puede comentarse en la reflexión |
| S8: dependencia `spring-boot-starter-hateoas` | `pom.xml` |
| S8: `EntityModel`, `CollectionModel`, `linkTo(methodOn(...))`, `withSelfRel()`, `withRel(...)` | Ensambladores en `hateoas/` y listados en los controladores |
| S8: nombres de enlace en minúscula y kebab-case (`lista-productos`, `actualizar-producto`) | Todos los enlaces siguen esa convención (`citas-mascota`, `actualizar-estado`, `crear-cita`, etc.) |
| S8: formato HAL con `_links` y `_embedded` | Respuestas `application/hal+json` |
| S8: enlaces a subrecursos (`/usuarios/{id}/pedidos`) | `citas-mascota`, `historial-mascota`, `ventas-cliente`, `recompensas-usuario` |
| S8: validar los enlaces con JUnit y con Postman/Newman | `HateoasEnlacesTest` (JUnit) y la colección de Postman del punto 5 |

## 5. Exportar el contrato e importarlo en Postman

**Opción A, sin levantar la API:** `./mvnw test` deja el contrato en `target/openapi/petsalud-openapi.json`.

**Opción B, con la API levantada:**

```bash
curl -s http://localhost:8080/v3/api-docs -o petsalud-openapi.json
```

**En Postman:**

1. **Import → File** → elegir `petsalud-openapi.json`. Postman crea una colección con todos los endpoints. En las opciones de importación, **Folder organization: Tags** agrupa las solicitudes en las mismas 9 carpetas que Swagger UI.
2. En la colección, pestaña **Variables**: revisar que `baseUrl` sea `http://localhost:8080` (o la IP del servidor).
3. Ejecutar **Autenticación → Iniciar sesión** con un usuario real y copiar el token.
4. En la colección, pestaña **Authorization**: tipo **Bearer Token**, pegar el token. Todas las solicitudes lo heredan.
5. Ejecutar las solicitudes y verificar el código de respuesta y los `_links`.

## 6. Capturas sugeridas para el informe

| Entregable del formato | Captura |
|---|---|
| 1. Diseño de endpoints | Swagger UI con los grupos desplegados; el detalle de `POST /api/citas` con sus parámetros, ejemplos y respuestas 201/400/401/403 |
| 2. Configuración del entorno | `pom.xml` con springdoc y HATEOAS; árbol de carpetas mostrando `config/` y `hateoas/` |
| 3. HATEOAS | Respuesta JSON de `GET /api/citas/{id}` con `_links`, y la misma cita después de cancelarla (sin `cancelar` ni `actualizar-estado`); código de `CitaModelAssembler` (uso de `EntityModel` y `linkTo(methodOn(...))`) |
| Evidencia de ejecución | `/v3/api-docs` en el navegador; la colección importada en Postman; consola con las pruebas en verde |
