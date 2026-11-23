# LogiTrack S.A. — Sistema de gestión y auditoría de bodegas

API REST con **Spring Boot** para controlar el inventario de varias bodegas: registra productos, bodegas y movimientos (entradas, salidas y transferencias), protege el acceso con **autenticación y roles** y guarda una **auditoría automática** de cada cambio. Incluye documentación **Swagger/OpenAPI 3** y un **frontend independiente** en HTML, CSS y JavaScript que se conecta a la API desde cualquier equipo de la red.

> Manual de usuario completo (PDF): [`docs/Manual_Usuario_LogiTrack.pdf`](docs/Manual_Usuario_LogiTrack.pdf)

---

## Contenido

1. [Funcionalidades](#funcionalidades)
2. [Tecnologías](#tecnologías)
3. [Estructura del repositorio](#estructura-del-repositorio)
4. [Instalación y ejecución de la API](#instalación-y-ejecución-de-la-api)
5. [Usuarios y roles](#usuarios-y-roles)
6. [Frontend independiente](#frontend-independiente)
7. [Conectar el frontend con la API](#conectar-el-frontend-con-la-api)
8. [Documentación con Swagger](#documentación-con-swagger)
9. [Ejemplos de endpoints](#ejemplos-de-endpoints)
10. [Reglas de negocio](#reglas-de-negocio)
11. [Manejo de errores](#manejo-de-errores)
12. [Diagrama de clases](#diagrama-de-clases)
13. [Capturas](#capturas)
14. [Autor](#autor)

---

## Funcionalidades

- **Bodegas:** crear, consultar, actualizar y eliminar (`id`, `nombre`, `ubicacion`, `capacidad`, `encargado`).
- **Productos:** CRUD completo (`id`, `nombre`, `categoria`, `stock`, `precio`). El stock solo cambia con movimientos.
- **Movimientos de inventario:** `ENTRADA`, `SALIDA` y `TRANSFERENCIA` entre bodegas, con fecha, usuario responsable, bodegas y productos con cantidades. Cada movimiento se registra completo o no se registra (transacción).
- **Auditoría automática:** cada `INSERT`, `UPDATE` y `DELETE` de bodegas y productos queda registrado con fecha y hora, usuario, entidad y valores anterior y nuevo. Se implementa con `@EntityListeners` de JPA.
- **Seguridad:** Spring Security con contraseñas BCrypt y roles `ADMIN` y `EMPLEADO`. Acepta **sesión** (cookie `JSESSIONID`, usada por Swagger) y **HTTP Basic** (cabecera `Authorization`, usada por el frontend independiente). No usa JWT.
- **Consultas y reportes:**
  - Productos con stock bajo (menos de 10 unidades).
  - Movimientos por rango de fechas (`BETWEEN`).
  - Auditorías por usuario o por tipo de operación.
  - Resumen general en JSON: stock total por bodega y productos más movidos.
- **Errores:** manejo global con `@RestControllerAdvice` y respuestas JSON para 400, 401, 403, 404, 409 y 500. Validaciones con `@NotBlank`, `@Size`, `@Min`, etc.
- **Documentación:** Swagger UI con OpenAPI 3.
- **Frontend:** página web para iniciar sesión, administrar bodegas y productos, registrar movimientos y ver reportes y auditoría. Se abre aparte de la API y se conecta por dirección IP.

## Tecnologías

| Componente | Versión |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.2 |
| Spring Security (sesión y HTTP Basic, BCrypt) | 7.1 |
| Spring Data JPA con Hibernate | 7.4 |
| Base de datos | MariaDB 13 o MySQL |
| Swagger / OpenAPI 3 (springdoc) | 3.1.1 |
| Validación y utilidades | Bean Validation, Lombok |
| Frontend | HTML, CSS y JavaScript (sin frameworks) |

## Estructura del repositorio

La API y el frontend son proyectos independientes:

```
<repositorio>/
├─ logitrack-api/                 API Spring Boot (se abre en IntelliJ)
│   ├─ src/main/java/com/logitrack/
│   │   ├─ config/                SecurityConfig, OpenApiConfig, AuditoriaListener, DatosIniciales
│   │   ├─ controller/            Auth, Bodega, Producto, Movimiento, Reporte, Auditoria
│   │   ├─ service/               Reglas de negocio y transacciones
│   │   ├─ repository/            Interfaces de Spring Data JPA
│   │   ├─ model/                 Entidades y enumeraciones
│   │   ├─ dto/                   Objetos de petición y respuesta
│   │   ├─ security/              UserDetailsServiceImpl y UsuarioActual
│   │   └─ exception/             Manejo global de errores
│   ├─ src/main/resources/
│   │   ├─ application.properties
│   │   ├─ schema.sql             Creación de las 7 tablas
│   │   └─ data.sql               Bodegas y productos de ejemplo
│   └─ pom.xml
├─ frontend/                      Frontend independiente (se abre en VS Code o en el navegador)
│   ├─ index.html
│   ├─ style.css
│   ├─ app.js
│   └─ config.js                  Dirección por defecto de la API
├─ docs/
│   ├─ Manual_Usuario_LogiTrack.pdf
│   └─ capturas/                  Imágenes del README
└─ README.md
```

---

## Instalación y ejecución de la API

### Requisitos

- **Java 21** (JDK)
- **MariaDB** o **MySQL** en ejecución
- No hace falta instalar Maven: el proyecto incluye `mvnw`

### 1. Obtener el proyecto

```bash
git clone <URL_DEL_REPOSITORIO>
cd <repositorio>/logitrack-api
```

### 2. Preparar la base de datos

La API crea sola la base `logitrack_db` (si no existe), las tablas con `schema.sql` y los datos de ejemplo con `data.sql`. Solo necesita un usuario con permisos. Con el usuario por defecto del proyecto:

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

Cuando aparezca `Started LogitrackApplication`, la API queda escuchando en el puerto **8080**. No tiene pantalla propia: se usa desde el [frontend](#frontend-independiente) o desde [Swagger](#documentación-con-swagger).

### 4. Comprobar que funciona

```bash
curl -u admin:admin123 http://localhost:8080/bodegas
```

Debe responder `200` con la lista de bodegas.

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

El usuario **admin** se crea automáticamente la primera vez que arranca la API.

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

---

## Frontend independiente

La carpeta `frontend/` es una página estática que **no forma parte de la API**: se abre en otro equipo (o en el mismo) y se conecta a ella por la red.

```
frontend/
├─ index.html
├─ style.css
├─ app.js
└─ config.js
```

Desde la página se puede iniciar sesión, administrar productos y bodegas (crear, editar y, como ADMIN, eliminar), agregar stock, registrar movimientos y consultar stock bajo, resumen y auditoría.

### Cómo abrirlo

- **VS Code:** abrir la carpeta `frontend/`, clic derecho en `index.html` y *Open with Live Server*.
- **Sin instalar nada:** doble clic en `index.html`.

### Dirección de la API (variable global)

La pantalla de inicio de sesión tiene el campo **Servidor de la API** y el botón **Probar conexión**. La dirección que se escribe queda guardada en el navegador. Además, `config.js` define la dirección por defecto en una variable global:

```javascript
window.LOGITRACK_API_URL = "http://localhost:8080";
```

Se puede escribir solo la IP (por ejemplo `192.168.1.50`); el puerto `8080` se agrega solo.

### Cómo se autentica

Como la página y la API están en equipos distintos, el navegador no reenvía la cookie de sesión. Por eso, después de iniciar sesión (`POST /auth/login`), el frontend envía el usuario y la contraseña en cada petición con la cabecera `Authorization` (HTTP Basic). Las credenciales se guardan solo mientras la pestaña esté abierta. Para ello la API habilita CORS para cualquier origen.

---

## Conectar el frontend con la API

El día de la prueba, la API puede correr en un equipo (por ejemplo, el del docente) y el frontend abrirse en otro.

**En el equipo de la API**

1. Arrancar la API (sección [Instalación y ejecución de la API](#instalación-y-ejecución-de-la-api)).
2. Permitir el puerto `8080` en el firewall. En Windows, aceptar el aviso de Java para redes privadas; en Linux con ufw: `sudo ufw allow 8080/tcp`.
3. Averiguar la IP del equipo: `ipconfig` en Windows; `ip a` o `hostname -I` en Linux y macOS (la dirección `192.168.x.x`).

**En el equipo del frontend**

1. Conectarse a la misma red.
2. Abrir `frontend/index.html` (Live Server o doble clic).
3. Escribir la IP del equipo de la API en **Servidor de la API** y pulsar **Probar conexión**. Debe decir «Conexión correcta».
4. Iniciar sesión (`admin` / `admin123`).

**Si no conecta**

| Síntoma | Qué revisar |
|---|---|
| «No se pudo conectar con...» | Firewall del equipo de la API, IP correcta, que la API esté corriendo |
| No conecta ni con el firewall abierto | La red aísla los equipos entre sí (común en redes de instituciones): usar un punto de acceso del celular |
| El login da 401 o hay error de CORS (F12 > Console) | La API que corre es una versión sin HTTP Basic ni CORS abierto |
| La página está en `https` | Abrir el frontend como archivo local o con Live Server (la API usa `http`) |

---

## Documentación con Swagger

Swagger UI: **http://localhost:8080/swagger-ui.html** (especificación OpenAPI en `/v3/api-docs`). Con la API en otro equipo, usar su IP.

Para probar los endpoints protegidos:

1. Abre **Autenticación › POST /auth/login**, pulsa *Try it out* y envía:
   ```json
   {"username":"admin","password":"admin123"}
   ```
2. El navegador guarda la cookie `JSESSIONID` y la usa en el resto de peticiones desde esa página.
3. Ejecuta cualquier otro endpoint, por ejemplo `GET /bodegas`.
4. Con `POST /auth/logout`, las siguientes peticiones responden `401`.

---

## Ejemplos de endpoints

Los ejemplos usan `curl` con HTTP Basic (`-u usuario:contraseña`). También se puede usar sesión con cookie: `-c sesion.txt` en el login y `-b sesion.txt` en las siguientes peticiones.

### Autenticación

```bash
# Registrar un empleado
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"maria","password":"clave123"}'

# Iniciar sesión (valida las credenciales y crea la sesión)
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'

# Usuario y rol de las credenciales enviadas
curl -u admin:admin123 http://localhost:8080/auth/me
```

Respuesta del login:

```json
{"username":"admin","rol":"ADMIN"}
```

### Bodegas y productos

```bash
# Listar bodegas
curl -u admin:admin123 http://localhost:8080/bodegas

# Crear una bodega
curl -u admin:admin123 -X POST http://localhost:8080/bodegas \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Bodega Cali","ubicacion":"Cali","capacidad":4000,"encargado":"Marta Díaz"}'

# Crear un producto (el stock inicial siempre es 0)
curl -u admin:admin123 -X POST http://localhost:8080/productos \
  -H "Content-Type: application/json" \
  -d '{"nombre":"Teclado","categoria":"Tecnología","precio":120000}'

# Productos con stock bajo (menos de 10 unidades)
curl -u admin:admin123 http://localhost:8080/productos/stock-bajo

# Eliminar un producto (solo ADMIN)
curl -u admin:admin123 -X DELETE http://localhost:8080/productos/5
```

### Movimientos

```bash
# Entrada: 50 laptops a la bodega 1
curl -u admin:admin123 -X POST http://localhost:8080/movimientos \
  -H "Content-Type: application/json" \
  -d '{"tipo":"ENTRADA","bodegaDestinoId":1,"detalles":[{"productoId":1,"cantidad":50}]}'

# Transferencia: 20 laptops de la bodega 1 a la 2
curl -u admin:admin123 -X POST http://localhost:8080/movimientos \
  -H "Content-Type: application/json" \
  -d '{"tipo":"TRANSFERENCIA","bodegaOrigenId":1,"bodegaDestinoId":2,"detalles":[{"productoId":1,"cantidad":20}]}'

# Movimientos por rango de fechas
curl -u admin:admin123 "http://localhost:8080/movimientos/entre-fechas?desde=2026-11-01&hasta=2026-11-30"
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
curl -u admin:admin123 http://localhost:8080/reportes/resumen

# Auditorías (solo ADMIN)
curl -u admin:admin123 http://localhost:8080/auditorias
curl -u admin:admin123 "http://localhost:8080/auditorias/por-usuario?usuario=maria"
curl -u admin:admin123 "http://localhost:8080/auditorias/por-operacion?operacion=UPDATE"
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
| 401 | Sin credenciales o credenciales incorrectas |
| 403 | El rol no permite la acción |
| 404 | El recurso no existe |
| 409 | Nombre duplicado o registro en uso |
| 500 | Error interno |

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

La arquitectura por capas (`controller` → `service` → `repository` → base de datos), con seguridad, manejo de errores y auditoría como módulos transversales, y un ejemplo de autenticación se explican en el [manual de usuario](docs/Manual_Usuario_LogiTrack.pdf).

## Capturas

Las imágenes van en `docs/capturas/`.

### Swagger

![Swagger: lista de endpoints](docs/capturas/swagger-endpoints.png)
![Swagger: login exitoso](docs/capturas/swagger-login.png)
![Swagger: endpoint protegido con sesión (200)](docs/capturas/swagger-protegido-200.png)
![Swagger: sin sesión (401)](docs/capturas/swagger-401.png)

### Frontend

![Inicio de sesión y conexión al servidor](docs/capturas/frontend-login.png)
![Productos](docs/capturas/frontend-productos.png)
![Registro de movimientos](docs/capturas/frontend-movimientos.png)
![Resumen](docs/capturas/frontend-resumen.png)
![Auditoría](docs/capturas/frontend-auditoria.png)

### Pruebas de seguridad y errores

![Empleado sin permiso para eliminar (403)](docs/capturas/prueba-403.png)
![Stock insuficiente (400)](docs/capturas/prueba-400-stock.png)

## Autor

**Daniel Castillo** — Grupo S2