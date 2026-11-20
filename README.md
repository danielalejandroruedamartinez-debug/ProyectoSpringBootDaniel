# LogiTrack S.A. — Sistema de gestión y auditoría de bodegas

API REST con **Spring Boot** para controlar el inventario de varias bodegas: registra productos, bodegas y movimientos (entradas, salidas y transferencias), protege el acceso con **sesión y roles** y guarda una **auditoría automática** de cada cambio. Incluye documentación **Swagger/OpenAPI 3** y un frontend web en HTML, CSS y JavaScript.

> Manual de usuario completo (PDF): [`docs/Manual_Usuario_LogiTrack.pdf`](docs/Manual_Usuario_LogiTrack.pdf)

---

## Contenido

1. [Funcionalidades](#funcionalidades)
2. [Tecnologías](#tecnologías)
3. [Estructura del proyecto](#estructura-del-proyecto)
4. [Instalación y ejecución](#instalación-y-ejecución)
5. [Usuarios y roles](#usuarios-y-roles)
6. [Frontend](#frontend)
7. [Documentación con Swagger](#documentación-con-swagger)
8. [Ejemplos de endpoints](#ejemplos-de-endpoints)
9. [Reglas de negocio](#reglas-de-negocio)
10. [Manejo de errores](#manejo-de-errores)
11. [Conectarse desde otro equipo](#conectarse-desde-otro-equipo)
12. [Diagrama de clases](#diagrama-de-clases)
13. [Capturas](#capturas)
14. [Autor](#autor)

---

## Funcionalidades

- **Bodegas:** crear, consultar, actualizar y eliminar (`id`, `nombre`, `ubicacion`, `capacidad`, `encargado`).
- **Productos:** CRUD completo (`id`, `nombre`, `categoria`, `stock`, `precio`). El stock solo cambia con movimientos.
- **Movimientos de inventario:** `ENTRADA`, `SALIDA` y `TRANSFERENCIA` entre bodegas, con fecha, usuario responsable, bodegas y productos con cantidades. Cada movimiento se registra completo o no se registra (transacción).
- **Auditoría automática:** cada `INSERT`, `UPDATE` y `DELETE` de bodegas y productos queda registrado con fecha y hora, usuario, entidad y valores anterior y nuevo. Se implementa con `@EntityListeners` de JPA.
- **Seguridad:** Spring Security con **login por sesión** (cookie `JSESSIONID`), contraseñas con BCrypt y roles `ADMIN` y `EMPLEADO`.
- **Consultas y reportes:**
  - Productos con stock bajo (menos de 10 unidades).
  - Movimientos por rango de fechas (`BETWEEN`).
  - Auditorías por usuario o por tipo de operación.
  - Resumen general en JSON: stock total por bodega y productos más movidos.
- **Errores:** manejo global con `@RestControllerAdvice` y respuestas JSON para 400, 401, 403, 404, 409 y 500. Validaciones con `@NotBlank`, `@Size`, `@Min`, etc.
- **Documentación:** Swagger UI con OpenAPI 3.
- **Frontend:** página web para iniciar sesión, administrar bodegas y productos, registrar movimientos y ver reportes y auditoría.

## Tecnologías

| Componente | Versión |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.2 |
| Spring Security (sesión, BCrypt) | 7.1 |
| Spring Data JPA con Hibernate | 7.4 |
| Base de datos | MariaDB 13 o MySQL |
| Swagger / OpenAPI 3 (springdoc) | 3.1.1 |
| Validación y utilidades | Bean Validation, Lombok |
| Frontend | HTML, CSS y JavaScript (sin frameworks) |

## Estructura del proyecto

```
logitrack/
├─ frontend/                      Página web (se empaqueta dentro de la aplicación)
│   ├─ index.html
│   ├─ style.css
│   └─ app.js
├─ docs/
│   ├─ Manual_Usuario_LogiTrack.pdf
│   └─ capturas/                  Imágenes del README
├─ src/main/java/com/logitrack/
│   ├─ config/                    SecurityConfig, OpenApiConfig, AuditoriaListener, DatosIniciales
│   ├─ controller/                Auth, Bodega, Producto, Movimiento, Reporte, Auditoria
│   ├─ service/                   Reglas de negocio y transacciones
│   ├─ repository/                Interfaces de Spring Data JPA
│   ├─ model/                     Entidades y enumeraciones
│   ├─ dto/                       Objetos de petición y respuesta
│   ├─ security/                  UserDetailsServiceImpl y UsuarioActual
│   └─ exception/                 Manejo global de errores
├─ src/main/resources/
│   ├─ application.properties
│   ├─ schema.sql                 Creación de las 7 tablas
│   └─ data.sql                   Bodegas y productos de ejemplo
└─ pom.xml
```

---

## Instalación y ejecución

### Requisitos

- **Java 21** (JDK)
- **MariaDB** o **MySQL** en ejecución
- No hace falta instalar Maven: el proyecto incluye `mvnw`

### 1. Obtener el proyecto

```bash
git clone <URL_DEL_REPOSITORIO>
cd logitrack
```

### 2. Preparar la base de datos

La aplicación crea sola la base `logitrack_db` (si no existe), las tablas con `schema.sql` y los datos de ejemplo con `data.sql`. Solo necesita un usuario con permisos. Con el usuario por defecto del proyecto:

```sql
CREATE USER 'logitrack'@'localhost' IDENTIFIED BY '1234';
GRANT ALL PRIVILEGES ON logitrack_db.* TO 'logitrack'@'localhost';
```

### 3. Ejecutar

**Desde el código fuente:**

```bash
./mvnw spring-boot:run          # Linux y macOS
mvnw.cmd spring-boot:run        # Windows
```

**Con el archivo `.jar`:**

```bash
./mvnw clean package -DskipTests
java -jar target/logitrack-0.0.1-SNAPSHOT.jar
```

Cuando aparezca `Started LogitrackApplication`, abre **http://localhost:8080/**.

### Configuración

Los valores por defecto sirven para una instalación local. Se pueden cambiar con variables de entorno, sin tocar el código:

| Variable | Valor por defecto | Descripción |
|---|---|---|
| `DB_URL` | `jdbc:mariadb://localhost:3306/logitrack_db?createDatabaseIfNotExist=true` | Dirección de la base. Para MySQL: `jdbc:mysql://localhost:3306/logitrack_db?createDatabaseIfNotExist=true` |
| `DB_USER` | `logitrack` | Usuario de la base de datos |
| `DB_PASSWORD` | `1234` | Contraseña de la base de datos |

Ejemplo con otro usuario:

```bash
# Linux y macOS
DB_USER=root DB_PASSWORD=mi_clave java -jar target/logitrack-0.0.1-SNAPSHOT.jar

# Windows (PowerShell)
$env:DB_USER="root"; $env:DB_PASSWORD="mi_clave"
java -jar target/logitrack-0.0.1-SNAPSHOT.jar
```

> `1234` y `admin123` son valores de desarrollo pensados para esta entrega académica. En un entorno real habría que cambiarlos.

---

## Usuarios y roles

El usuario **admin** se crea automáticamente la primera vez que arranca la aplicación.

| Usuario | Contraseña | Rol |
|---|---|---|
| `admin` | `admin123` | ADMIN |

Los usuarios nuevos se crean con `POST /auth/register` y siempre tienen rol **EMPLEADO**.

| Acción | EMPLEADO | ADMIN |
|---|:---:|:---:|
| Consultar bodegas, productos, movimientos y reportes | Sí | Sí |
| Crear y editar bodegas y productos | Sí | Sí |
| Registrar movimientos | Sí | Sí |
| Eliminar bodegas y productos | No | Sí |
| Consultar auditorías | No | Sí |

## Frontend

La carpeta `frontend/` se empaqueta dentro de la aplicación, así que se sirve desde la misma dirección que la API:

**http://localhost:8080/**

Desde la página se puede iniciar sesión, administrar productos y bodegas (crear, editar y, como ADMIN, eliminar), agregar stock, registrar movimientos y consultar stock bajo, resumen y auditoría.

Para desarrollar el frontend con *Live Server* de VS Code (puerto 5500), el backend ya permite ese origen con CORS. En la evaluación conviene usar siempre la dirección del servidor (ver [Conectarse desde otro equipo](#conectarse-desde-otro-equipo)).

## Documentación con Swagger

Swagger UI: **http://localhost:8080/swagger-ui.html** (especificación OpenAPI en `/v3/api-docs`).

La autenticación es por sesión, no por token. Para probar los endpoints protegidos:

1. Abre **Autenticación › POST /auth/login**, pulsa *Try it out* y envía:
   ```json
   {"username":"admin","password":"admin123"}
   ```
2. El navegador guarda la cookie `JSESSIONID` y la usa en el resto de peticiones desde esa página.
3. Ejecuta cualquier otro endpoint, por ejemplo `GET /bodegas`.
4. Con `POST /auth/logout`, las siguientes peticiones responden `401`.

---

## Ejemplos de endpoints

Los ejemplos usan `curl` con un archivo de cookies (`-c` guarda la sesión, `-b` la reutiliza).

### Autenticación

```bash
# Registrar un empleado
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"maria","password":"clave123"}'

# Iniciar sesión (guarda la cookie en sesion.txt)
curl -c sesion.txt -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'

# Usuario de la sesión actual
curl -b sesion.txt http://localhost:8080/auth/me
```

Respuesta del login:

```json
{"username":"admin","rol":"ADMIN"}
```

### Bodegas y productos

```bash
# Listar bodegas
curl -b sesion.txt http://localhost:8080/bodegas

# Crear una bodega
curl -b sesion.txt -X POST http://localhost:8080/bodegas \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Bodega Cali","ubicacion":"Cali","capacidad":4000,"encargado":"Marta Díaz"}'

# Crear un producto (el stock inicial siempre es 0)
curl -b sesion.txt -X POST http://localhost:8080/productos \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Teclado","categoria":"Tecnología","precio":120000}'

# Productos con stock bajo (menos de 10 unidades)
curl -b sesion.txt http://localhost:8080/productos/stock-bajo

# Eliminar un producto (solo ADMIN)
curl -b sesion.txt -X DELETE http://localhost:8080/productos/5
```

### Movimientos

```bash
# Entrada: 50 laptops a la bodega 1
curl -b sesion.txt -X POST http://localhost:8080/movimientos \
  -H "Content-Type: application/json" \
  -d '{"tipo":"ENTRADA","bodegaDestinoId":1,"detalles":[{"productoId":1,"cantidad":50}]}'

# Transferencia: 20 laptops de la bodega 1 a la 2
curl -b sesion.txt -X POST http://localhost:8080/movimientos \
  -H "Content-Type: application/json" \
  -d '{"tipo":"TRANSFERENCIA","bodegaOrigenId":1,"bodegaDestinoId":2,"detalles":[{"productoId":1,"cantidad":20}]}'

# Movimientos por rango de fechas
curl -b sesion.txt "http://localhost:8080/movimientos/entre-fechas?desde=2026-11-01&hasta=2026-11-30"
```

Respuesta de una transferencia (`201 Created`):

```json
{
  "id": 2,
  "fecha": "2026-11-15T18:43:55",
  "tipo": "TRANSFERENCIA",
  "usuario": "admin",
  "bodegaOrigen": "Bodega Bucaramanga",
  "bodegaDestino": "Bodega Bogotá",
  "detalles": [ { "productoId": 1, "producto": "Laptop", "cantidad": 20 } ]
}
```

### Reportes y auditoría

```bash
# Resumen general
curl -b sesion.txt http://localhost:8080/reportes/resumen

# Auditorías (solo ADMIN)
curl -b sesion.txt http://localhost:8080/auditorias
curl -b sesion.txt "http://localhost:8080/auditorias/por-usuario?usuario=maria"
curl -b sesion.txt "http://localhost:8080/auditorias/por-operacion?operacion=UPDATE"
```

Respuesta del resumen:

```json
{
  "stockPorBodega": [
    { "bodega": "Bodega Bucaramanga", "total": 125 },
    { "bodega": "Bodega Bogotá", "total": 20 }
  ],
  "productosMasMovidos": [
    { "producto": "Mouse", "totalMovido": 105 },
    { "producto": "Laptop", "totalMovido": 70 }
  ]
}
```

### Tabla de endpoints

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/auth/register` | Público |
| POST | `/auth/login` | Público |
| POST | `/auth/logout` | Autenticado |
| GET | `/auth/me` | Autenticado |
| GET, POST | `/bodegas` | Autenticado |
| GET, PUT | `/bodegas/{id}` | Autenticado |
| DELETE | `/bodegas/{id}` | ADMIN |
| GET, POST | `/productos` | Autenticado |
| GET | `/productos/stock-bajo` | Autenticado |
| GET, PUT | `/productos/{id}` | Autenticado |
| DELETE | `/productos/{id}` | ADMIN |
| GET, POST | `/movimientos` | Autenticado |
| GET | `/movimientos/entre-fechas?desde=&hasta=` | Autenticado |
| GET | `/movimientos/{id}` | Autenticado |
| GET | `/reportes/resumen` | Autenticado |
| GET | `/auditorias`, `/auditorias/por-usuario`, `/auditorias/por-operacion` | ADMIN |

---

## Reglas de negocio

Un movimiento se valida según su tipo:

| Tipo | Bodegas | Efecto en el stock |
|---|---|---|
| `ENTRADA` | Solo destino | Suma a la bodega destino y al total del producto |
| `SALIDA` | Solo origen | Resta de la bodega origen y del total del producto; exige stock suficiente |
| `TRANSFERENCIA` | Origen y destino distintos | Mueve unidades entre bodegas; el total del producto no cambia |

- El stock por bodega se guarda en la tabla `stock_bodega`; `producto.stock` guarda el total.
- Todo el registro va en una transacción: si un producto no tiene stock suficiente, **no se aplica ningún cambio**.
- Los nombres de bodegas y productos son únicos. No se puede eliminar un registro que ya tiene movimientos (responde `409`).

## Manejo de errores

Todos los errores usan el mismo formato JSON:

```json
{
  "fecha": "2026-11-15T18:33:17",
  "status": 404,
  "error": "Not Found",
  "mensaje": "Bodega no encontrada con id 999",
  "ruta": "/bodegas/999",
  "detalles": null
}
```

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos (con `detalles` por campo) o regla de negocio, como stock insuficiente |
| 401 | Sin sesión o credenciales incorrectas |
| 403 | El rol no permite la acción |
| 404 | El recurso no existe |
| 409 | Nombre duplicado o registro en uso |
| 500 | Error interno |

---

## Conectarse desde otro equipo

El servidor (quien ejecuta la aplicación) y el cliente (quien la usa) pueden ser equipos distintos de la misma red.

> Abre siempre la dirección del servidor, por ejemplo `http://192.168.1.50:8080/`. No abras `index.html` directamente desde el computador: el login usa una cookie y el navegador no la envía si la página y la API vienen de direcciones distintas.

**En el equipo servidor**

1. Arrancar la aplicación (sección [Instalación y ejecución](#instalación-y-ejecución)).
2. Permitir el puerto `8080` en el firewall. En Windows, aceptar el aviso de Java para redes privadas; en Linux con ufw: `sudo ufw allow 8080/tcp`.
3. Averiguar la IP: `ipconfig` en Windows, `hostname -I` en Linux y macOS.

**En el equipo cliente**

1. Conectarse a la misma red.
2. Comprobar que se alcanza: `curl -i http://IP_DEL_SERVIDOR:8080/` debe responder `200`.
3. Abrir `http://IP_DEL_SERVIDOR:8080/` e iniciar sesión.

Si no conecta, revisar el firewall del servidor. Algunas redes de instituciones aíslan los equipos entre sí; en ese caso, conectar ambos a un punto de acceso creado con un celular.

---

## Diagrama de clases

```mermaid
classDiagram
    class Usuario {
        Long id
        String username
        String password
        Rol rol
    }
    class Bodega {
        Long id
        String nombre
        String ubicacion
        Integer capacidad
        String encargado
    }
    class Producto {
        Long id
        String nombre
        String categoria
        Integer stock
        BigDecimal precio
    }
    class StockBodega {
        Long id
        Integer cantidad
    }
    class Movimiento {
        Long id
        LocalDateTime fecha
        TipoMovimiento tipo
    }
    class MovimientoDetalle {
        Long id
        Integer cantidad
    }
    class Auditoria {
        Long id
        OperacionAuditoria operacion
        LocalDateTime fechaHora
        String usuario
        String entidad
        String valorAnterior
        String valorNuevo
    }
    class Rol {
        <<enumeration>>
        ADMIN
        EMPLEADO
    }
    class TipoMovimiento {
        <<enumeration>>
        ENTRADA
        SALIDA
        TRANSFERENCIA
    }
    class OperacionAuditoria {
        <<enumeration>>
        INSERT
        UPDATE
        DELETE
    }

    Usuario "1" --> "*" Movimiento : registra
    Movimiento "*" --> "0..1" Bodega : origen
    Movimiento "*" --> "0..1" Bodega : destino
    Movimiento "1" *-- "*" MovimientoDetalle : contiene
    MovimientoDetalle "*" --> "1" Producto
    StockBodega "*" --> "1" Bodega
    StockBodega "*" --> "1" Producto
    Usuario ..> Rol
    Movimiento ..> TipoMovimiento
    Auditoria ..> OperacionAuditoria
```

La arquitectura por capas (`controller` → `service` → `repository` → base de datos), con seguridad, manejo de errores y auditoría como módulos transversales, se explica con diagramas en el [manual de usuario](docs/Manual_Usuario_LogiTrack.pdf).

## Capturas

Las imágenes van en `docs/capturas/`.

### Swagger

![Swagger: lista de endpoints](docs/capturas/swagger-endpoints.png)
![Swagger: login exitoso](docs/capturas/swagger-login.png)
![Swagger: endpoint protegido con sesión (200)](docs/capturas/swagger-protegido-200.png)
![Swagger: sin sesión (401)](docs/capturas/swagger-401.png)

### Frontend

![Inicio de sesión](docs/capturas/frontend-login.png)
![Productos](docs/capturas/frontend-productos.png)
![Registro de movimientos](docs/capturas/frontend-movimientos.png)
![Resumen](docs/capturas/frontend-resumen.png)
![Auditoría](docs/capturas/frontend-auditoria.png)

### Pruebas de seguridad y errores

![Empleado sin permiso para eliminar (403)](docs/capturas/prueba-403.png)
![Stock insuficiente (400)](docs/capturas/prueba-400-stock.png)

## Autor

**Daniel Castillo** — Grupo S2