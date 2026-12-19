#!/usr/bin/env python3
"""
Carga datos de demostración ordenados en una base de datos PetSalud recién creada.

El script usa la propia API (no escribe SQL directo), de modo que los datos pasan por las mismas
validaciones y reglas de negocio que en producción: las contraseñas quedan cifradas con BCrypt,
los roles se asignan según la seguridad del sistema y las citas respetan los estados válidos.

Datos que crea:
  - 2 veterinarios y 2 clientes (el ADMIN ya lo crea DataInitializer al arrancar).
  - 3 mascotas, 5 productos del catálogo, 3 citas y 1 registro de expediente médico.
  - No crea ventas, puntos, pedidos a proveedor ni notificaciones: esas funciones se generan
    en vivo durante la demostración.

Uso (en la carpeta del proyecto, con la aplicación levantada y la base vacía):
    python3 scripts/cargar_datos_demo.py

Lee ADMIN_EMAIL, ADMIN_PASSWORD y APP_PORT del archivo .env. La contraseña de los usuarios de
demostración se puede cambiar con la variable de entorno DEMO_PASSWORD.
"""
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime, timedelta, timezone
from zoneinfo import ZoneInfo, ZoneInfoNotFoundError


def leer_env(ruta=".env"):
    """Devuelve las variables del archivo .env como diccionario (las del sistema tienen prioridad)."""
    valores = {}
    if os.path.exists(ruta):
        with open(ruta, encoding="utf-8") as archivo:
            for linea in archivo:
                linea = linea.strip()
                if linea and not linea.startswith("#") and "=" in linea:
                    clave, valor = linea.split("=", 1)
                    valores[clave.strip()] = valor.strip().strip('"').strip("'")
    valores.update({k: v for k, v in os.environ.items() if k in valores or k == "DEMO_PASSWORD"})
    return valores


ENV = leer_env()
BASE = f"http://localhost:{ENV.get('APP_PORT', '8080')}"
ADMIN_EMAIL = ENV.get("ADMIN_EMAIL", "admin@petsalud.cl")
ADMIN_PASSWORD = ENV.get("ADMIN_PASSWORD", "")
DEMO_PASSWORD = ENV.get("DEMO_PASSWORD", "Demo2026!")


def llamar(metodo, ruta, token=None, cuerpo=None, params=None):
    """Hace una solicitud a la API y devuelve el JSON de respuesta. Detiene el script si falla."""
    url = BASE + ruta + ("?" + urllib.parse.urlencode(params) if params else "")
    datos = json.dumps(cuerpo).encode("utf-8") if cuerpo is not None else None
    solicitud = urllib.request.Request(url, data=datos, method=metodo)
    solicitud.add_header("Content-Type", "application/json")
    if token:
        solicitud.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(solicitud) as respuesta:
            texto = respuesta.read().decode("utf-8")
            return json.loads(texto) if texto else None
    except urllib.error.HTTPError as error:
        sys.exit(f"ERROR {error.code} en {metodo} {ruta}: {error.read().decode('utf-8')}")
    except urllib.error.URLError as error:
        sys.exit(f"No se pudo conectar con {BASE} ({error.reason}). ¿Está levantada la aplicación?")


def zona_chile():
    """Zona horaria de Chile. Windows no trae la base de zonas horarias, así que se usa UTC-3 como respaldo."""
    try:
        return ZoneInfo("America/Santiago")
    except ZoneInfoNotFoundError:
        return timezone(timedelta(hours=-3))


def login(email, password):
    return llamar("POST", "/api/login", cuerpo={"email": email, "password": password})["token"]


def main():
    if not ADMIN_PASSWORD:
        sys.exit("Falta ADMIN_PASSWORD en el archivo .env.")

    admin = login(ADMIN_EMAIL, ADMIN_PASSWORD)

    # El script solo trabaja sobre una base recién creada, para no mezclar datos de demostración
    # con datos de prueba anteriores.
    usuarios = llamar("GET", "/api/usuarios", admin).get("_embedded", {}).get("usuarios", [])
    if len(usuarios) > 1:
        sys.exit("La base ya tiene usuarios además del ADMIN. Vacíela primero con: docker compose down -v")

    print("Creando usuarios...")
    veterinarios = [
        llamar("POST", "/api/usuarios/interno", admin, {
            "email": "valentina.rojas@petsalud.cl", "password": DEMO_PASSWORD, "nombre": "Valentina",
            "apellido": "Rojas", "telefono": "+56 9 6123 4501", "direccion": "Av. Providencia 1234, Santiago",
            "rol": "VETERINARIO"}),
        llamar("POST", "/api/usuarios/interno", admin, {
            "email": "tomas.munoz@petsalud.cl", "password": DEMO_PASSWORD, "nombre": "Tomás",
            "apellido": "Muñoz", "telefono": "+56 9 6123 4502", "direccion": "Av. Providencia 1234, Santiago",
            "rol": "VETERINARIO"}),
    ]
    clientes = [
        llamar("POST", "/api/usuarios/registro", None, {
            "email": "carla@mail.cl", "password": DEMO_PASSWORD, "nombre": "Carla", "apellido": "Soto",
            "telefono": "+56 9 8765 4321", "direccion": "Los Aromos 456, Ñuñoa"}),
        llamar("POST", "/api/usuarios/registro", None, {
            "email": "diego@mail.cl", "password": DEMO_PASSWORD, "nombre": "Diego", "apellido": "Pérez",
            "telefono": "+56 9 8765 1234", "direccion": "Las Encinas 789, Maipú"}),
    ]
    vet1, vet2 = (v["id"] for v in veterinarios)
    carla, diego = (c["id"] for c in clientes)

    print("Creando mascotas...")
    luna = llamar("POST", f"/api/mascotas/propietario/{carla}", admin, {
        "nombre": "Luna", "especie": "Perro", "raza": "Labrador", "fechaNacimiento": "2021-03-14", "sexo": "Hembra"})["id"]
    michi = llamar("POST", f"/api/mascotas/propietario/{carla}", admin, {
        "nombre": "Michi", "especie": "Gato", "raza": "Siamés", "fechaNacimiento": "2022-08-02", "sexo": "Macho"})["id"]
    rocky = llamar("POST", f"/api/mascotas/propietario/{diego}", admin, {
        "nombre": "Rocky", "especie": "Perro", "raza": "Beagle", "fechaNacimiento": "2019-11-20", "sexo": "Macho"})["id"]

    print("Creando productos...")
    productos = [
        ("Alimento perro adulto 15 kg", "Alimento seco para perros adultos de raza mediana", 32990, 30, "Alimentos"),
        ("Alimento gato adulto 7,5 kg", "Alimento seco para gatos adultos esterilizados", 24990, 25, "Alimentos"),
        ("Antiparasitario interno", "Comprimidos para perros y gatos de hasta 10 kg", 12990, 20, "Medicamentos"),
        ("Shampoo hipoalergénico", "Shampoo para pieles sensibles, 500 ml", 6990, 15, "Accesorios"),
        # Stock 6: con dos ventas queda bajo el umbral (5) y genera el pedido a proveedor en la demostración.
        ("Collar reflectante", "Collar ajustable con banda reflectante", 4990, 6, "Accesorios"),
    ]
    ids_productos = {}
    for nombre, descripcion, precio, stock, categoria in productos:
        creado = llamar("POST", "/api/productos", admin, {
            "nombre": nombre, "descripcion": descripcion, "precio": precio, "stock": stock, "categoria": categoria})
        ids_productos[nombre] = creado["id"]

    print("Creando citas y expediente...")
    hoy = datetime.now(zona_chile()).date()
    manana = hoy + timedelta(days=1)
    pasado = hoy + timedelta(days=2)

    # Cita de mañana: es la que recibe el recordatorio automático.
    llamar("POST", "/api/citas", admin, params={
        "mascotaId": luna, "veterinarioId": vet1, "fechaHora": f"{manana}T10:00:00", "motivo": "Vacuna antirrábica"})
    llamar("POST", "/api/citas", admin, params={
        "mascotaId": rocky, "veterinarioId": vet2, "fechaHora": f"{pasado}T11:30:00", "motivo": "Control anual"})
    # Cita de hoy ya atendida, con su registro en el expediente médico.
    atendida = llamar("POST", "/api/citas", admin, params={
        "mascotaId": michi, "veterinarioId": vet1, "fechaHora": f"{hoy}T09:00:00", "motivo": "Desparasitación"})
    llamar("PUT", f"/api/citas/{atendida['id']}/estado", admin, params={"estado": "Completada"})
    llamar("POST", "/api/expedientes", admin, params={"mascotaId": michi, "veterinarioId": vet1}, cuerpo={
        "descripcion": "Control y desparasitación interna",
        "diagnostico": "Paciente sano, peso adecuado (4,2 kg)",
        "tratamiento": "Antiparasitario interno, repetir en 3 meses"})

    print()
    print("Datos de demostración cargados.")
    print(f"  ADMIN:        {ADMIN_EMAIL} (contraseña del archivo .env)")
    print(f"  Veterinarios: valentina.rojas@petsalud.cl (id {vet1}), tomas.munoz@petsalud.cl (id {vet2})")
    print(f"  Clientes:     carla@mail.cl (id {carla}), diego@mail.cl (id {diego})")
    print(f"  Contraseña de los usuarios de demostración: {DEMO_PASSWORD}")
    print(f"  Mascotas:     Luna (id {luna}) y Michi (id {michi}) de Carla; Rocky (id {rocky}) de Diego")
    print(f"  Productos:    " + ", ".join(f"{n} (id {i})" for n, i in ids_productos.items()))
    print(f"  Citas:        Luna mañana {manana} 10:00 (Agendada), Rocky {pasado} 11:30 (Agendada), Michi hoy (Completada)")


if __name__ == "__main__":
    main()
