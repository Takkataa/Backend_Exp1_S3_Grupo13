# Backend Clínica PetSalud

API REST de la Clínica PetSalud con seguridad basada en **Spring Security + JWT**.
Proyecto de la asignatura Desarrollo Backend II (PBY2202). **Evaluación Final (Semana 9):** se agregan las funciones del caso PetSalud que faltaban (puntos automáticos, pedidos a proveedor, reporte de más vendidos y recordatorios automáticos). Semana 8: documentación de la API con **OpenAPI / Swagger UI** y enlaces dinámicos con **HATEOAS**, sobre la seguridad y las pruebas de las semanas anteriores. También incorpora las reglas de negocio pedidas en la retroalimentación de la Sumativa 2.

**Repositorio:** https://github.com/Takkataa/Backend_Exp1_S3_Grupo13

## Entregas de este repositorio

El nombre `Backend_Exp1_S3_Grupo13` viene de la primera entrega (Experiencia 1, Semana 3). Se mantuvo para no romper los enlaces ya entregados; el repositorio contiene la evolución completa del proyecto. La rama `main` siempre tiene la **versión más reciente (Evaluación Final, Semana 9)**. Cada entrega anterior se puede revisar en su commit:

| Entrega | Contenido | Commit |
|---|---|---|
| Sumativa 1 (Semana 3) | Seguridad con Spring Security + JWT, roles y Docker Compose | `3d63fd0` (8 nov 2026) |
| Sumativa 2 (Semana 6) | 118 pruebas (seguridad, servicios), H2, JaCoCo y auditoría de seguridad | `b76653e` (30 nov 2026) |
| Sumativa 3 (Semana 8) | OpenAPI / Swagger UI, HATEOAS y mejoras según la retroalimentación de la Sumativa 2 | 152 pruebas (14 dic 2026) |
| Evaluación Final (Semana 9) | Puntos automáticos, reporte de más vendidos, recordatorios automáticos y pedidos a proveedor | `main` (diciembre 2026) |

Para ver una entrega anterior: `git checkout <commit>` (y `git checkout main` para volver).

## Qué incluye

- Autenticación con **JWT** (sin sesiones): el cliente hace login y envía el token en cada solicitud.
- Contraseñas cifradas con **BCrypt**.
- Autorización por **roles** (`@PreAuthorize`) y por propiedad del recurso (un cliente solo ve lo suyo).
- 52 endpoints: usuarios, mascotas, citas, expedientes médicos, productos, ventas, notificaciones, recompensas, pedidos a proveedor y reportes.
- **Documentación OpenAPI 3** generada con springdoc: contrato en `/v3/api-docs` e interfaz interactiva en `/swagger-ui.html`.
- **HATEOAS (formato HAL)**: las respuestas de mascotas, citas, expedientes, productos, ventas y recompensas incluyen `_links` hacia los recursos relacionados y las acciones disponibles.
- **Errores coherentes**: los datos inválidos responden 400 y los conflictos 409, con un cuerpo estándar `application/problem+json` (RFC 7807).
- **Reglas de negocio** (retroalimentación de la Sumativa 2): las citas se cancelan sin borrarse, los estados siguen transiciones válidas, no se agenda dos veces al mismo veterinario a la misma hora, los expedientes incompletos se rechazan y la venta es atómica.
- **Funciones del caso PetSalud** (Evaluación Final): cada compra suma puntos automáticamente, el stock bajo genera pedidos a proveedor, hay un reporte de productos más vendidos y los recordatorios de citas se envían solos cada día.
- Ejecución con **Docker Compose** (API + MySQL).
- **Monitoreo de seguridad**: logins fallidos, accesos denegados (403) y solicitudes sin token (401) quedan en el log.
- **170 pruebas automáticas** (JUnit 5 + Mockito): servicios, reglas de negocio, funciones del caso, seguridad, contrato OpenAPI y enlaces HATEOAS, con reporte de cobertura JaCoCo.

## Requisitos

- Docker con Compose v2 (`docker compose version`) y Git.
- No hace falta instalar Java, Maven ni MySQL.

## Inicio rápido

```bash
git clone https://github.com/Takkataa/Backend_Exp1_S3_Grupo13.git petsalud && cd petsalud
cp .env.example .env              # Windows: copy .env.example .env
chmod 600 .env                    # solo Linux/macOS
openssl rand -base64 64           # copia el resultado y pégalo en JWT_SECRET
nano .env                         # cambia las contraseñas y pega JWT_SECRET
docker compose up -d --build      # la primera vez tarda unos minutos
docker compose logs -f app        # espera: "Started BackendpetsaludApplication"
```

Comprobar que funciona (debe responder **401**, porque la API está viva y protegida):

```bash
curl -i http://localhost:8080/api/productos
```

Para entrar desde otro equipo usa `http://<IP-del-servidor>:8080` (IP con `hostname -I`) y permite el puerto 8080 en el firewall.

## Configuración (archivo `.env`)

| Variable | Qué es |
|---|---|
| `DB_PASSWORD`, `DB_ROOT_PASSWORD` | Contraseñas de MySQL (obligatorias) |
| `DB_NAME`, `DB_USER` | Base y usuario de MySQL (por defecto `petsalud_db`, `petsalud`) |
| `JWT_SECRET` | Clave para firmar tokens: Base64, mínimo 32 bytes. **Obligatoria: sin ella la API no arranca** (no hay clave de respaldo) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Primer administrador, se crea solo al arrancar |
| `APP_PORT`, `DB_HOST_PORT` | Puertos del equipo: API (8080) y MySQL (3307, solo local) |
| `INVENTARIO_UMBRAL_STOCK`, `INVENTARIO_CANTIDAD_REPOSICION` | Bajo qué stock se pide al proveedor y cuántas unidades (por defecto 5 y 20) |
| `FIDELIZACION_PESOS_POR_PUNTO` | Pesos de compra por cada punto (por defecto 100) |
| `RECORDATORIOS_CRON` | Hora del envío diario de recordatorios (por defecto `0 0 9 * * *`, 9:00 de Chile; `-` lo desactiva) |

El archivo `.env` **no se sube a Git** (está en `.gitignore`); solo se sube `.env.example`.

### Ejecutar sin Docker (desde el IDE o con Maven)

La aplicación **no arranca si falta `JWT_SECRET`**. Si no usas Docker, defínela antes de iniciarla:

```bash
# Linux / macOS
export JWT_SECRET="$(openssl rand -base64 64 | tr -d '\n')"
./mvnw spring-boot:run
```

```powershell
# Windows PowerShell (la clave queda solo para esa ventana)
$bytes = New-Object byte[] 64
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
.\mvnw.cmd spring-boot:run
```

En IntelliJ IDEA o VS Code agrégala en *Run Configuration → Environment variables*. Si falta, el arranque se detiene con el mensaje
`Falta la variable de entorno JWT_SECRET...`. Las pruebas (`mvnw test`) no la necesitan: usan su propia clave de prueba.

## Roles

| Rol | Equivale a | Puede |
|---|---|---|
| `CLIENTE` | Cliente | Sus propios datos, mascotas, citas, compras, notificaciones y recompensas; ver el catálogo |
| `VETERINARIO` | Empleado | Citas, expedientes, inventario, ventas y notificaciones |
| `ADMIN` | Gerente | Todo, incluida la gestión de usuarios |

- `POST /api/usuarios/registro` (público) siempre crea un **CLIENTE**, aunque se envíe otro rol.
- Solo un ADMIN crea empleados u otros administradores con `POST /api/usuarios/interno`.
- Respuestas: **401** sin token o token inválido · **403** sin permiso para esa operación.

## Usar la API

```bash
# 1) Login: devuelve {"token":"...","tipo":"Bearer",...}
curl -X POST http://localhost:8080/api/login -H "Content-Type: application/json" \
  -d '{"email":"admin@petsalud.cl","password":"<ADMIN_PASSWORD>"}'

# 2) Usar el token en las demás solicitudes
curl http://localhost:8080/api/usuarios -H "Authorization: Bearer <TOKEN>"
```

Rutas públicas: solo `/api/login` y `/api/usuarios/registro`. El token dura 1 hora.

## Documentación OpenAPI (Swagger UI) y HATEOAS

Con la API levantada:

| Qué | Dónde |
|---|---|
| Interfaz interactiva Swagger UI | http://localhost:8080/swagger-ui.html |
| Contrato OpenAPI en JSON (para Postman) | http://localhost:8080/v3/api-docs |
| Contrato en YAML | http://localhost:8080/v3/api-docs.yaml |

Ambas rutas son públicas, pero **probar** los endpoints desde Swagger UI sigue exigiendo el token:
ejecuta `POST /api/login`, copia el `token` y pégalo en el botón **Authorize** (sin la palabra `Bearer`).

Sin levantar la API: `./mvnw test` genera el contrato en `target/openapi/petsalud-openapi.json`
(lo escribe la prueba `OpenApiDocumentacionTest`). En Postman: **Import → File** y elegir ese archivo.

Ejemplo de respuesta con HATEOAS (`GET /api/citas/10`, formato HAL):

```json
{
  "id": 10, "fechaHora": "2026-12-15T10:30:00", "estado": "Agendada", "motivo": "Vacuna antirrábica",
  "mascota": { "id": 1, "nombre": "Firulais", "...": "..." },
  "_links": {
    "self":               { "href": "http://localhost:8080/api/citas/10" },
    "citas":              { "href": "http://localhost:8080/api/citas" },
    "mascota":            { "href": "http://localhost:8080/api/mascotas/1" },
    "expedientes":        { "href": "http://localhost:8080/api/expedientes/mascota/1" },
    "citas-mascota":      { "href": "http://localhost:8080/api/citas/mascota/1" },
    "agenda-veterinario": { "href": "http://localhost:8080/api/citas/veterinario/2" },
    "actualizar-estado":  { "href": "http://localhost:8080/api/citas/10/estado" },
    "cancelar":           { "href": "http://localhost:8080/api/citas/10" }
  }
}
```

Guía completa para probar y documentar (enlaces de cada entidad, checklist de Swagger y Postman): `docs/GUIA_OPENAPI_HATEOAS.md`.

## Pruebas con Postman

- Colección lista para importar: `docs/postman/PetSalud_Informe.postman_collection.json` (10 pruebas: JWT, roles, CSRF, XSS y SQL Injection).
  Ajusta las variables `baseUrl` y `adminPassword` y ejecuta los requests **en orden**.
- Guía con los 44 endpoints: `docs/GUIA_COMPLETA.md`, sección 6.

## Pruebas automáticas (JUnit 5 + Mockito + JaCoCo)

Las pruebas usan una base **H2 en memoria**, así que **no necesitan MySQL ni Docker**: solo Java 17+.

La batería incluye **94 pruebas de seguridad y arranque**, **41 pruebas unitarias de servicios** (11 de Cita; 9 de Venta; 6 de ExpedienteMedico y Mascota; 5 de inventario; 2 de fidelización y 2 de recordatorios), **8 pruebas de reglas de negocio** (7 a través de la API y 1 de venta atómica), **6 pruebas de las funciones del caso** a través de la API y **21 pruebas de documentación** (8 del contrato OpenAPI y 13 de enlaces HATEOAS). Las pruebas unitarias utilizan Mockito para simular los repositorios; las de integración verifican autenticación y permisos con Spring Security y MockMvc.

Desde la raíz del proyecto, en Linux o macOS:

```bash
./mvnw clean test
```

En Windows PowerShell o en la terminal de VS Code:

```powershell
.\mvnw.cmd clean test
```

La ejecución registrada el **30 de noviembre de 2026** (semana 6) terminó con **BUILD SUCCESS: 118 pruebas, 0 fallas, 0 errores y 0 omitidas**. En la semana 8 se agregaron 21 pruebas de documentación (139, ejecución del 12 de diciembre de 2026: BUILD SUCCESS) y luego 13 pruebas de reglas de negocio (152). Para la Evaluación Final se agregaron 16 pruebas de las funciones del caso y 2 de ventas con unidades repetidas, para un total de **170**.

| Métrica global JaCoCo | Cobertura |
|---|---|
| Instrucciones | 74,45 % (1.361 de 1.828) |
| Decisiones | 75 % (45 de 60) |
| Líneas | 73,61 % (318 de 432) |

Cobertura medida en la semana 6 (antes de las reglas de negocio de la semana 8):

| Servicio requerido | Pruebas unitarias | Cobertura de instrucciones |
|---|---:|---:|
| `CitaServiceImpl` | 6 | 95 % |
| `ExpedienteMedicoServiceImpl` | 6 | 100 % |
| `MascotaServiceImpl` | 6 | 100 % |
| `VentaServiceImpl` | 6 | 100 % |

Los porcentajes se calculan a partir de los contadores del XML de JaCoCo. La cobertura global incluye otros componentes del proyecto; aprobar estas pruebas no garantiza que todas las reglas de negocio y todos los casos límite estén cubiertos.

| Reporte | Dónde queda |
|---|---|
| Resultado de cada prueba (XML/TXT) | `target/surefire-reports/` |
| Cobertura de código (HTML) | `target/site/jacoco/index.html` (abrir en el navegador) |
| Contadores de cobertura (XML/CSV) | `target/site/jacoco/jacoco.xml` y `target/site/jacoco/jacoco.csv` |

Organización:

```
src/test/java/com/petsalud/backendpetsalud/
├── support/SeguridadTestBase.java      Datos de prueba (un usuario por rol) y atajos para MockMvc
├── security/                           Pruebas de seguridad
│   ├── JwtUtilTest.java                Unitarias: generar/validar JWT (expirado, falsificado, alterado)
│   ├── AuthorizationServiceTest.java   Unitarias con Mockito: "un cliente solo accede a lo suyo"
│   ├── AutenticacionTest.java          Login, registro público y cuentas internas
│   ├── FiltroJwtTest.java              Filtro JWT, 401, cabeceras de seguridad, sin sesión ni Basic Auth
│   ├── ConfiguracionJwtSecretTest.java Sin JWT_SECRET (o inválido) la aplicación no arranca
│   └── AuditoriaSeguridadTest.java     Monitoreo: logins fallidos, 401 y 403 quedan en el log
├── controller/*SeguridadTest.java      Acceso por rol a Cita, ExpedienteMedico, Mascota y Venta (401 / 403 / permitido)
├── controller/ReglasNegocioTest.java   Cancelar conserva la cita, estados y transiciones, horario ocupado, expediente incompleto
├── documentacion/                      Semana 8: contrato OpenAPI y enlaces HATEOAS
│   ├── OpenApiDocumentacionTest.java   /v3/api-docs público, JWT declarado, rutas y operaciones documentadas, exporta el JSON
│   └── HateoasEnlacesTest.java         _links de las 6 entidades, colecciones HAL, 201 + Location y errores 400
├── service/                            Pruebas unitarias de servicios con Mockito
│   ├── CitaServiceImplTest.java         Agendamiento, estados válidos, transiciones, horario ocupado y cancelación
│   ├── VentaAtomicaTest.java            Integración: si falla el segundo producto, no se descuenta ningún stock
│   ├── ExpedienteMedicoServiceImplTest.java  Registro, consultas, historial, referencias y eliminación
│   ├── MascotaServiceImplTest.java      Propietarios, actualización y relaciones con citas y expedientes
│   └── VentaServiceImplTest.java        Ventas, productos, compradores, totales y stock
└── BackendpetsaludApplicationTests     Arranque del contexto
src/test/resources/application.properties   Configuración de pruebas (H2 y clave JWT de prueba)
```

Detalle de la configuración, matriz de permisos probada y hallazgos: `docs/PRUEBAS_SEGURIDAD.md`.

### Mejoras según la retroalimentación de la Sumativa 2

Cada mejora se hizo con el ciclo **rojo → verde**: primero se escribió la prueba que describe lo que el sistema *debería* hacer (falló), luego se corrigió el código hasta que pasó.

| Observación | Cambio en el código | Prueba |
|---|---|---|
| La prueba de cancelación esperaba `deleteById`, es decir, validaba el defecto | `cancelarCita` conserva la cita con estado `Cancelada` y la devuelve (200). Las acciones `cancelar` y `actualizar-estado` desaparecen de sus `_links` | `debeCancelarCitaConservandolaConEstadoCancelada`, `cancelar_conservaLaCita` |
| No había casos de estados inválidos | Enum `EstadoCita` con transiciones: solo `Agendada → Completada` o `Agendada → Cancelada`. Estado inexistente: 400; transición no permitida: 409 | `debeRechazarEstadoInvalido`, `debeRechazarCambioDesdeEstadoFinal`, `estadoInvalido_400`, `completadaNoSeCancela_409` |
| No había casos de horario ocupado | Antes de agendar se revisa si el veterinario ya tiene una cita activa a esa hora (409). Una cita cancelada libera el horario | `debeRechazarHorarioOcupado`, `horarioOcupado_409`, `horarioLiberadoAlCancelar` |
| No había casos de expediente incompleto | Bean Validation (`@NotBlank`, `@Valid`): descripción, diagnóstico y tratamiento son obligatorios. Responde 400 con la lista de campos en `errores` | `expedienteIncompleto_400` |
| La venta no era atómica | Se valida el stock de todos los productos antes de descontar y `@Transactional` deshace cualquier cambio si algo falla | `VentaAtomicaTest.ventaFallida_noDescuentaNingunStock` |

Pendiente: la revisión de horario no bloquea dos solicitudes **simultáneas** para el mismo horario. Para eso haría falta un bloqueo en la base de datos (por ejemplo, `@Lock(PESSIMISTIC_WRITE)` sobre la agenda del veterinario) y una prueba con dos hilos.

## Funciones del caso PetSalud (Evaluación Final)

| Necesidad del caso | Cómo funciona | Endpoint | Rol |
|---|---|---|---|
| Sistema de puntos por compras | Cada venta crea una recompensa automática: 1 punto por cada $100 del total | Automático en `POST /api/ventas`; se consulta en `GET /api/recompensas/usuario/{id}` | — |
| Pedidos automáticos a proveedores | Si una venta deja un producto con menos de 5 unidades, se genera un pedido de 20 unidades (uno solo mientras esté pendiente). Al recibirlo, se suma al stock | `GET /api/pedidos-proveedor`, `GET /api/pedidos-proveedor/{id}`, `PUT /api/pedidos-proveedor/{id}/recibir` | ADMIN |
| Reportes de productos más demandados | Ranking por unidades vendidas y monto, en un período opcional | `GET /api/reportes/productos-mas-vendidos?desde=&hasta=&top=` | ADMIN |
| Recordatorios automáticos de controles y vacunas | Todos los días a las 9:00 se avisa al dueño de cada cita Agendada del día siguiente, sin repetir avisos | Automático; también a mano con `POST /api/recordatorios/enviar?fecha=` | ADMIN |

Las cuatro funciones son parte de la misma transacción o servicio que las origina, están documentadas en Swagger (secciones "Pedidos a proveedor", "Reportes" y "Notificaciones") y los pedidos y el reporte responden con enlaces HATEOAS (`recibir` solo aparece mientras el pedido está pendiente).

## Monitoreo de seguridad

La clase `SecurityAuditLogger` registra en el log los eventos de seguridad, siempre con el prefijo `SEGURIDAD`:

| Evento | Nivel | Ejemplo de línea |
|---|---|---|
| Login correcto | INFO | `SEGURIDAD LOGIN_EXITOSO email=carla@mail.cl ip=192.168.1.20` |
| Login fallido | WARN | `SEGURIDAD LOGIN_FALLIDO email=carla@mail.cl ip=192.168.1.20` |
| Sin token o token inválido (401) | WARN | `SEGURIDAD NO_AUTENTICADO GET /api/mascotas/5 ip=192.168.1.20` |
| Sin permiso (403) | WARN | `SEGURIDAD ACCESO_DENEGADO usuario=carla@mail.cl DELETE /api/mascotas/5 ip=192.168.1.20` |

- **Nunca** se registran contraseñas ni tokens.
- Los saltos de línea que envía el cliente se reemplazan por `_`, para que nadie pueda escribir líneas falsas en el log (*log injection*).
- Muchos `LOGIN_FALLIDO` seguidos para el mismo email o IP indican un posible ataque de fuerza bruta.

```bash
docker compose logs app | grep SEGURIDAD                 # todos los eventos
docker compose logs app | grep LOGIN_FALLIDO             # solo logins fallidos
docker compose logs -f app | grep --line-buffered SEGURIDAD   # en vivo
```

## Operación

| Acción | Comando |
|---|---|
| Ver estado | `docker compose ps` |
| Ver logs de la API | `docker compose logs -f app` |
| Detener (conserva los datos) | `docker compose stop` |
| Volver a iniciar | `docker compose start` |
| Actualizar tras `git pull` | `docker compose up -d --build` |
| Borrar todo, **incluida la base de datos** | `docker compose down -v` |

Los datos de MySQL viven en el volumen `petsalud-db-data`: reconstruir la API no los borra.

### Datos de demostración

Para partir con una base limpia y datos ordenados (sin registros de pruebas anteriores):

```bash
docker compose down -v                  # borra la base de datos
docker compose up -d --build            # la crea vacía; DataInitializer crea el ADMIN
docker compose logs -f app              # espera "Started BackendpetsaludApplication" y sal con Ctrl+C
python3 scripts/cargar_datos_demo.py    # carga los datos a través de la API
```

El script crea 2 veterinarios, 2 clientes (`carla@mail.cl` y `diego@mail.cl`), 3 mascotas, 5 productos, 3 citas (una para mañana, que recibe el recordatorio) y un registro de expediente médico. No crea ventas, puntos, pedidos a proveedor ni notificaciones: esas funciones se generan durante la demostración. La contraseña de los usuarios de demostración es `Demo2026!` (se cambia con la variable `DEMO_PASSWORD`); el script solo se ejecuta sobre una base recién creada.

## Seguridad en resumen

- JWT firmado (HMAC-SHA) con expiración de 1 hora; el secreto sale **solo** de la variable `JWT_SECRET`: no hay clave de respaldo en el código y, si falta, la API no arranca.
- Monitoreo: logins fallidos, 401 y 403 quedan registrados en el log (ver "Monitoreo de seguridad").
- Filtro que valida el token en cada solicitud y carga al usuario desde la base de datos.
- Sesiones desactivadas (stateless) y CSRF deshabilitado: el token va en el header `Authorization`, que el navegador no envía solo.
- Consultas parametrizadas (Spring Data JPA) contra inyección SQL.
- Respuestas con `Content-Security-Policy`, `X-Content-Type-Options: nosniff` y `X-Frame-Options: DENY`.
- Swagger UI y `/v3/api-docs` usan una cadena de seguridad propia: son públicos y con una CSP que solo permite recursos del mismo servidor; los endpoints documentados siguen exigiendo JWT.
- Contenedor de la API con usuario sin privilegios; MySQL solo visible desde `127.0.0.1`.

## Estructura

```
src/main/java/com/petsalud/backendpetsalud/
├── config/       OpenApiConfig (contrato OpenAPI y esquema JWT) y ProgramacionConfig (tareas programadas)
├── controller/   Endpoints REST (@PreAuthorize + anotaciones OpenAPI) y ManejadorGlobalErrores
├── hateoas/      Ensambladores que agregan los enlaces HATEOAS a cada entidad
├── service/      Lógica de negocio
├── repository/   Acceso a datos (Spring Data JPA)
├── entity/       Entidades JPA y enum Rol
├── dto/          Objetos del login y fila del reporte de más vendidos
└── security/     SecurityConfig, JwtUtil, JwtAuthenticationFilter, UsuarioDetailsService,
                  UsuarioDetails, AuthorizationService, DataInitializer
src/test/          Pruebas JUnit (ver sección "Pruebas automáticas")
docs/             Guía completa, pruebas de seguridad y colección de Postman
scripts/          cargar_datos_demo.py (datos de demostración ordenados)
Dockerfile · docker-compose.yml · .env.example
```

## Más documentación

- `docs/GUIA_COMPLETA.md`: despliegue en Ubuntu, respaldos, ejecución sin Docker y guía de pruebas de los 44 endpoints.
- `docs/PRUEBAS_SEGURIDAD.md`: configuración del entorno de pruebas, permisos probados por rol y hallazgos.
- `docs/GUIA_OPENAPI_HATEOAS.md`: semana 8, cómo usar Swagger UI, exportar el contrato, importarlo en Postman y qué enlaces devuelve cada entidad.
