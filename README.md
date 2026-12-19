# Backend Clínica PetSalud

Backend de la Clínica Veterinaria PetSalud, desarrollado para la Evaluación Final Transversal de Desarrollo Backend II (PBY2202), Grupo 13.

La clínica necesita gestionar citas y expedientes médicos, controlar su inventario y ventas, premiar a sus clientes y proteger los datos personales y médicos. Este proyecto entrega esas funciones como una API REST segura, documentada y lista para ejecutarse con Docker.

**Repositorio:** https://github.com/Takkataa/Backend_Exp1_S3_Grupo13

## Entregas de este repositorio

El nombre `Backend_Exp1_S3_Grupo13` viene de la primera entrega y se mantuvo para no romper los enlaces ya entregados. La rama `main` tiene siempre la **versión más reciente (Evaluación Final)**. Cada entrega anterior se puede revisar en su commit:

| Entrega | Contenido | Commit |
|---|---|---|
| Sumativa 1 (Semana 3) | Seguridad con JWT, roles y Docker Compose | `3d63fd0` |
| Sumativa 2 (Semana 6) | Pruebas automatizadas y cobertura | `b76653e` |
| Sumativa 3 (Semana 8) | Documentación OpenAPI y HATEOAS, y mejoras de la retroalimentación | `99601fc` |
| Evaluación Final (Semana 9) | Funciones del caso: puntos, pedidos a proveedor, reportes y recordatorios | `main` |

Para ver una entrega anterior: `git checkout <commit>` (y `git checkout main` para volver).

## Qué permite hacer

**Citas y expedientes médicos**
- Agendar citas de una mascota con un veterinario. Un veterinario no puede tener dos citas a la misma hora.
- Completar o cancelar citas. Una cita cancelada se conserva en el historial.
- Llevar el expediente médico de cada mascota (diagnósticos, tratamientos y vacunas).
- Enviar recordatorios automáticos: todos los días a las 9:00 se avisa a los dueños de las mascotas con cita al día siguiente.

**Inventario y ventas**
- Mantener el catálogo de productos, medicamentos y alimentos con su stock.
- Registrar ventas. Cada producto de la lista es una unidad: `[5, 5]` compra dos unidades del producto 5.
- Generar pedidos a proveedor automáticamente cuando un producto queda con menos de 5 unidades, y registrar su recepción.
- Consultar el reporte de productos más vendidos en un período.

**Fidelización y notificaciones**
- Registro de clientes y sus mascotas.
- Puntos automáticos por cada compra: 1 punto por cada $100.
- Notificaciones a los usuarios (promociones, eventos y recordatorios).

**Seguridad y protección de datos**
- Inicio de sesión con token JWT y contraseñas cifradas.
- Acceso según el rol de cada usuario. Un cliente solo ve sus propios datos y mascotas, y el expediente médico está restringido al personal de la clínica.

## Roles

| Rol | En la clínica | Puede |
|---|---|---|
| `CLIENTE` | Cliente | Sus datos, mascotas, citas, compras, puntos y notificaciones; ver el catálogo |
| `VETERINARIO` | Personal de la clínica | Citas, expedientes médicos, inventario, ventas y notificaciones |
| `ADMIN` | Gerente | Todo, incluidos usuarios, pedidos a proveedor y reportes |

El registro público siempre crea un `CLIENTE`. Las cuentas del personal las crea un `ADMIN`.

## Requisitos

- Docker con Compose v2 y Git.
- No hace falta instalar Java, Maven ni MySQL.

## Puesta en marcha

```bash
git clone https://github.com/Takkataa/Backend_Exp1_S3_Grupo13.git petsalud && cd petsalud
cp .env.example .env              # Windows: copy .env.example .env
openssl rand -base64 64           # copia el resultado en JWT_SECRET dentro de .env
nano .env                         # define las contraseñas y JWT_SECRET
docker compose up -d --build      # la primera vez tarda unos minutos
docker compose logs -f app        # espera "Started BackendpetsaludApplication" y sal con Ctrl+C
```

La API queda en `http://localhost:8080`. Desde otro equipo, usa la IP del servidor en lugar de `localhost`.

## Configuración (archivo `.env`)

| Variable | Qué es |
|---|---|
| `DB_PASSWORD`, `DB_ROOT_PASSWORD` | Contraseñas de la base de datos (obligatorias) |
| `JWT_SECRET` | Clave para firmar los tokens (obligatoria) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Primer administrador, se crea solo al arrancar |
| `INVENTARIO_UMBRAL_STOCK`, `INVENTARIO_CANTIDAD_REPOSICION` | Bajo qué stock se pide al proveedor y cuántas unidades (5 y 20) |
| `FIDELIZACION_PESOS_POR_PUNTO` | Pesos de compra por cada punto (100) |
| `RECORDATORIOS_CRON` | Hora del envío diario de recordatorios (9:00) |

El archivo `.env` no se sube a Git; solo se sube `.env.example`.

## Datos de demostración

Para partir con una base limpia y datos de ejemplo:

```bash
docker compose down -v                  # borra la base de datos
docker compose up -d --build            # la crea vacía, con el ADMIN
# espera a que la API arranque (docker compose logs -f app)
python3 scripts/cargar_datos_demo.py    # carga los datos de ejemplo (requiere Python 3)
```

Se crean 2 veterinarios, 2 clientes (`carla@mail.cl` y `diego@mail.cl`), 3 mascotas, 5 productos, 3 citas (una para el día siguiente) y un registro médico. La contraseña de estos usuarios es `Demo2026!`. Las ventas, puntos y pedidos se generan al usar la API.

## Usar la API

La forma más simple es **Swagger UI**, en `http://localhost:8080/swagger-ui.html`:

1. Ejecuta `POST /api/login` con un email y contraseña y copia el `token` de la respuesta.
2. Presiona **Authorize**, pega el token y confirma.
3. Prueba cualquier endpoint con **Try it out → Execute**.

Para Postman, importa el contrato desde `http://localhost:8080/v3/api-docs` (**Import → Link**) o la colección `docs/postman/PetSalud_Informe.postman_collection.json`.

## Ejecutar las pruebas

Las pruebas no necesitan Docker ni MySQL, solo Java 17:

```bash
./mvnw clean test          # Windows: .\mvnw.cmd clean test
```

Se ejecutan 176 pruebas. El reporte de cobertura queda en `target/site/jacoco/index.html`.

## Comandos útiles

| Acción | Comando |
|---|---|
| Ver estado | `docker compose ps` |
| Ver registros de la API | `docker compose logs -f app` |
| Detener (conserva los datos) | `docker compose stop` |
| Volver a iniciar | `docker compose start` |
| Actualizar tras `git pull` | `docker compose up -d --build` |
| Borrar todo, incluida la base de datos | `docker compose down -v` |

## Más documentación

- `docs/GUIA_COMPLETA.md`: instalación en un servidor Ubuntu, respaldos y ejecución sin Docker.
- `docs/GUIA_OPENAPI_HATEOAS.md`: uso de Swagger UI y Postman.
- `docs/PRUEBAS_SEGURIDAD.md`: detalle de las pruebas de seguridad.
