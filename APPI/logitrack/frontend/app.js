// ============================================================
//  LogiTrack S.A. - Frontend
//  Consume la API de Spring Boot (puerto 8080) con sesión por cookie.
//  Permite consultar, crear, editar y eliminar bodegas y productos,
//  registrar movimientos y ver reportes y auditoría.
// ============================================================

// Si la página se abre desde Live Server (otro puerto), la API se busca en el puerto 8080
// del mismo host. Si Spring sirve la página, se usa la misma dirección (sin prefijo).
const API = location.port === "8080" ? "" : "http://" + (location.hostname || "localhost") + ":8080";

const $ = (id) => document.getElementById(id);

let sesion = null;   // { username, rol }
let bodegas = [];    // lista en memoria para los selectores de movimientos
let productos = [];
let productoPreseleccionado = null;   // id del producto al que se le quiere agregar stock

function esAdmin() {
    return sesion !== null && sesion.rol === "ADMIN";
}

// ---------- Llamadas a la API ----------

async function api(ruta, opciones = {}) {
    let respuesta;
    try {
        respuesta = await fetch(API + ruta, {
            credentials: "include",            // envía y recibe la cookie de sesión
            headers: { "Content-Type": "application/json" },
            ...opciones,
        });
    } catch (e) {
        const error = new Error("No se pudo conectar con el servidor. Revisa que la aplicación esté corriendo en el puerto 8080.");
        error.status = 0;
        throw error;
    }

    const texto = await respuesta.text();
    let datos = null;
    try {
        datos = texto ? JSON.parse(texto) : null;
    } catch (e) {
        datos = null;
    }

    if (!respuesta.ok) {
        const error = new Error((datos && datos.mensaje) || "Error " + respuesta.status);
        error.status = respuesta.status;
        error.detalles = datos && datos.detalles;
        throw error;
    }
    return datos;
}

// ---------- Mensajes ----------

function mostrarMensaje(texto, esError = false) {
    const el = $("mensaje");
    el.textContent = texto;
    el.className = esError ? "mensaje error" : "mensaje ok";
}

function textoError(error) {
    if (error.detalles && typeof error.detalles === "object") {
        return error.message + ": " + Object.values(error.detalles).join(". ");
    }
    return error.message;
}

function mostrarError(error) {
    if (error.status === 401) {
        mostrarLogin();
        $("login-error").textContent = "Tu sesión terminó. Inicia sesión otra vez.";
        return;
    }
    mostrarMensaje(textoError(error), true);
}

// ---------- Tablas ----------

function boton(texto, clase, alHacerClic) {
    const b = document.createElement("button");
    b.type = "button";
    b.className = clase;
    b.textContent = texto;
    b.addEventListener("click", alHacerClic);
    return b;
}

// Columna con los botones Editar y (solo ADMIN) Eliminar
function columnaAcciones(alEditar, alEliminar, extras = []) {
    return {
        titulo: "Acciones",
        celda: (fila) => {
            const caja = document.createElement("div");
            caja.className = "acciones";
            extras.forEach((extra) =>
                caja.appendChild(boton(extra.texto, "peque", () => extra.accion(fila))));
            caja.appendChild(boton("Editar", "peque contorno", () => alEditar(fila)));
            if (esAdmin()) {
                caja.appendChild(boton("Eliminar", "peque peligro", () => alEliminar(fila)));
            }
            return caja;
        },
    };
}

// Las celdas se llenan con textContent para no interpretar HTML que venga de la base de datos
function tabla(columnas, filas) {
    if (!filas || filas.length === 0) {
        const p = document.createElement("p");
        p.className = "vacio";
        p.textContent = "No hay resultados para mostrar.";
        return p;
    }

    const t = document.createElement("table");
    const cabecera = t.createTHead().insertRow();
    columnas.forEach((c) => {
        const th = document.createElement("th");
        th.textContent = c.titulo;
        cabecera.appendChild(th);
    });

    const cuerpo = t.createTBody();
    filas.forEach((fila) => {
        const tr = cuerpo.insertRow();
        columnas.forEach((c) => {
            const celda = tr.insertCell();
            if (c.celda) {
                celda.appendChild(c.celda(fila));
            } else {
                const valor = c.valor(fila);
                celda.textContent = valor === null || valor === undefined ? "" : valor;
                if (c.largo) celda.className = "largo";
            }
        });
    });

    const envoltura = document.createElement("div");
    envoltura.className = "tabla-scroll";
    envoltura.appendChild(t);
    return envoltura;
}

function pintar(idContenedor, columnas, filas) {
    $(idContenedor).replaceChildren(tabla(columnas, filas));
}

function formatearFecha(texto) {
    return texto ? texto.replace("T", " ").substring(0, 19) : "";
}

// ---------- Vistas ----------

function mostrarLogin() {
    sesion = null;
    $("vista-login").classList.remove("oculto");
    $("vista-app").classList.add("oculto");
    $("barra-usuario").classList.add("oculto");
}

function mostrarApp(datosSesion) {
    sesion = datosSesion;
    $("vista-login").classList.add("oculto");
    $("vista-app").classList.remove("oculto");
    $("barra-usuario").classList.remove("oculto");
    $("usuario-actual").textContent = sesion.username + " (" + sesion.rol + ")";
    // La auditoría solo la puede consultar un ADMIN
    $("nav-auditoria").classList.toggle("oculto", !esAdmin());
    cambiarPanel("panel-productos");
}

// ---------- Paneles ----------

const cargadores = {
    "panel-productos": cargarProductos,
    "panel-bodegas": cargarBodegas,
    "panel-movimientos": prepararMovimientos,
    "panel-stock": cargarStockBajo,
    "panel-resumen": cargarResumen,
    "panel-auditoria": cargarAuditoria,
};

function cambiarPanel(idPanel) {
    mostrarMensaje("");
    document.querySelectorAll(".panel").forEach((p) => p.classList.add("oculto"));
    $(idPanel).classList.remove("oculto");
    document.querySelectorAll("nav button").forEach((b) =>
        b.classList.toggle("activo", b.dataset.panel === idPanel));
    cargadores[idPanel]();
}

// ============================================================
//  PRODUCTOS
// ============================================================

async function cargarProductos() {
    try {
        const [listaProductos, listaBodegas] = await Promise.all([api("/productos"), api("/bodegas")]);
        productos = listaProductos;
        bodegas = listaBodegas;
        llenarSelectBodegas($("prod-bodega-inicial"));
        pintar("tabla-productos", [
            { titulo: "ID", valor: (p) => p.id },
            { titulo: "Producto", valor: (p) => p.nombre },
            { titulo: "Categoría", valor: (p) => p.categoria },
            { titulo: "Stock", valor: (p) => p.stock },
            { titulo: "Precio", valor: (p) => p.precio },
            columnaAcciones(editarProducto, eliminarProducto,
                [{ texto: "Agregar stock", accion: irAAgregarStock }]),
        ], productos);
    } catch (e) { mostrarError(e); }
}

function limpiarFormProducto() {
    $("form-producto").reset();
    $("prod-id").value = "";
    $("btn-guardar-prod").textContent = "Agregar producto";
    $("btn-cancelar-prod").classList.add("oculto");
    mostrarStockInicial(true);
}

// El stock inicial solo se pide al crear un producto, no al editarlo
function mostrarStockInicial(visible) {
    $("grupo-stock-inicial").classList.toggle("oculto", !visible);
    $("grupo-bodega-inicial").classList.toggle("oculto", !visible);
}

// Lleva al panel de movimientos con una ENTRADA lista para ese producto
function irAAgregarStock(p) {
    productoPreseleccionado = p.id;
    cambiarPanel("panel-movimientos");
}

function editarProducto(p) {
    $("prod-id").value = p.id;
    $("prod-nombre").value = p.nombre;
    $("prod-categoria").value = p.categoria;
    $("prod-precio").value = p.precio;
    $("btn-guardar-prod").textContent = "Guardar cambios";
    $("btn-cancelar-prod").classList.remove("oculto");
    mostrarStockInicial(false);
    $("prod-nombre").focus();
}

async function eliminarProducto(p) {
    if (!confirm('¿Eliminar el producto "' + p.nombre + '"?')) return;
    try {
        await api("/productos/" + p.id, { method: "DELETE" });
        mostrarMensaje('Producto "' + p.nombre + '" eliminado.');
        limpiarFormProducto();
        cargarProductos();
    } catch (e) { mostrarError(e); }
}

$("form-producto").addEventListener("submit", async (evento) => {
    evento.preventDefault();
    const id = $("prod-id").value;
    const cuerpo = {
        nombre: $("prod-nombre").value.trim(),
        categoria: $("prod-categoria").value.trim(),
        precio: parseFloat($("prod-precio").value),
    };
    try {
        const guardado = await api(id ? "/productos/" + id : "/productos", {
            method: id ? "PUT" : "POST",
            body: JSON.stringify(cuerpo),
        });

        let mensaje = id ? "Producto actualizado." : "Producto agregado.";

        // Stock inicial (solo al crear): se registra como una ENTRADA para que quede trazabilidad
        const stockInicial = parseInt($("prod-stock-inicial").value, 10) || 0;
        const bodegaId = Number($("prod-bodega-inicial").value);
        if (!id && stockInicial > 0) {
            try {
                await api("/movimientos", {
                    method: "POST",
                    body: JSON.stringify({
                        tipo: "ENTRADA",
                        bodegaOrigenId: null,
                        bodegaDestinoId: bodegaId,
                        detalles: [{ productoId: guardado.id, cantidad: stockInicial }],
                    }),
                });
                mensaje += " Stock inicial registrado: " + stockInicial + " unidades.";
            } catch (e) {
                limpiarFormProducto();
                cargarProductos();
                mostrarError(new Error("El producto se creó, pero no se pudo registrar el stock inicial: " + e.message));
                return;
            }
        }
        mostrarMensaje(mensaje);
        limpiarFormProducto();
        cargarProductos();
    } catch (e) { mostrarError(e); }
});

$("btn-cancelar-prod").addEventListener("click", limpiarFormProducto);

// ============================================================
//  BODEGAS
// ============================================================

async function cargarBodegas() {
    try {
        bodegas = await api("/bodegas");
        pintar("tabla-bodegas", [
            { titulo: "ID", valor: (b) => b.id },
            { titulo: "Nombre", valor: (b) => b.nombre },
            { titulo: "Ubicación", valor: (b) => b.ubicacion },
            { titulo: "Capacidad", valor: (b) => b.capacidad },
            { titulo: "Encargado", valor: (b) => b.encargado },
            columnaAcciones(editarBodega, eliminarBodega),
        ], bodegas);
    } catch (e) { mostrarError(e); }
}

function limpiarFormBodega() {
    $("form-bodega").reset();
    $("bod-id").value = "";
    $("btn-guardar-bod").textContent = "Agregar bodega";
    $("btn-cancelar-bod").classList.add("oculto");
}

function editarBodega(b) {
    $("bod-id").value = b.id;
    $("bod-nombre").value = b.nombre;
    $("bod-ubicacion").value = b.ubicacion;
    $("bod-capacidad").value = b.capacidad;
    $("bod-encargado").value = b.encargado;
    $("btn-guardar-bod").textContent = "Guardar cambios";
    $("btn-cancelar-bod").classList.remove("oculto");
    $("bod-nombre").focus();
}

async function eliminarBodega(b) {
    if (!confirm('¿Eliminar la bodega "' + b.nombre + '"?')) return;
    try {
        await api("/bodegas/" + b.id, { method: "DELETE" });
        mostrarMensaje('Bodega "' + b.nombre + '" eliminada.');
        limpiarFormBodega();
        cargarBodegas();
    } catch (e) { mostrarError(e); }
}

$("form-bodega").addEventListener("submit", async (evento) => {
    evento.preventDefault();
    const id = $("bod-id").value;
    const cuerpo = {
        nombre: $("bod-nombre").value.trim(),
        ubicacion: $("bod-ubicacion").value.trim(),
        capacidad: parseInt($("bod-capacidad").value, 10),
        encargado: $("bod-encargado").value.trim(),
    };
    try {
        await api(id ? "/bodegas/" + id : "/bodegas", {
            method: id ? "PUT" : "POST",
            body: JSON.stringify(cuerpo),
        });
        mostrarMensaje(id ? "Bodega actualizada." : "Bodega agregada.");
        limpiarFormBodega();
        cargarBodegas();
    } catch (e) { mostrarError(e); }
});

$("btn-cancelar-bod").addEventListener("click", limpiarFormBodega);

// ============================================================
//  MOVIMIENTOS
// ============================================================

function llenarSelectBodegas(select) {
    select.replaceChildren();
    bodegas.forEach((b) => select.add(new Option(b.nombre, b.id)));
}

// Según el tipo se muestran solo las bodegas que aplican
function actualizarCamposMovimiento() {
    const tipo = $("mov-tipo").value;
    $("grupo-origen").classList.toggle("oculto", tipo === "ENTRADA");
    $("grupo-destino").classList.toggle("oculto", tipo === "SALIDA");
}

function agregarLinea() {
    const fila = document.createElement("div");
    fila.className = "linea";

    const selector = document.createElement("select");
    selector.className = "linea-producto";
    selector.setAttribute("aria-label", "Producto");
    productos.forEach((p) =>
        selector.add(new Option(p.nombre + " (stock " + p.stock + ")", p.id)));

    const cantidad = document.createElement("input");
    cantidad.type = "number";
    cantidad.min = "1";
    cantidad.step = "1";
    cantidad.value = "1";
    cantidad.className = "linea-cantidad";
    cantidad.setAttribute("aria-label", "Cantidad");

    const quitar = boton("Quitar", "peque peligro", () => {
        if ($("lineas-productos").children.length > 1) fila.remove();
    });

    fila.append(selector, cantidad, quitar);
    $("lineas-productos").appendChild(fila);
}

function reiniciarLineas() {
    $("lineas-productos").replaceChildren();
    agregarLinea();
}

async function prepararMovimientos() {
    try {
        const [listaBodegas, listaProductos] = await Promise.all([api("/bodegas"), api("/productos")]);
        bodegas = listaBodegas;
        productos = listaProductos;
        llenarSelectBodegas($("mov-origen"));
        llenarSelectBodegas($("mov-destino"));
        reiniciarLineas();
        if (productoPreseleccionado !== null) {
            $("mov-tipo").value = "ENTRADA";
            $("lineas-productos").querySelector(".linea-producto").value = String(productoPreseleccionado);
            productoPreseleccionado = null;
        }
        actualizarCamposMovimiento();
        await buscarMovimientos();
    } catch (e) { mostrarError(e); }
}

async function buscarMovimientos() {
    const desde = $("mov-desde").value;
    const hasta = $("mov-hasta").value;
    if (!desde || !hasta) {
        mostrarMensaje("Elige las dos fechas para buscar.", true);
        return;
    }
    try {
        const movimientos = await api("/movimientos/entre-fechas?desde=" + desde + "&hasta=" + hasta);
        pintar("tabla-movimientos", [
            { titulo: "ID", valor: (m) => m.id },
            { titulo: "Fecha", valor: (m) => formatearFecha(m.fecha) },
            { titulo: "Tipo", valor: (m) => m.tipo },
            { titulo: "Usuario", valor: (m) => m.usuario },
            { titulo: "Origen", valor: (m) => m.bodegaOrigen },
            { titulo: "Destino", valor: (m) => m.bodegaDestino },
            { titulo: "Productos", valor: (m) => m.detalles.map((d) => d.producto + " x" + d.cantidad).join(", ") },
        ], movimientos);
    } catch (e) { mostrarError(e); }
}

$("mov-tipo").addEventListener("change", actualizarCamposMovimiento);
$("btn-agregar-linea").addEventListener("click", agregarLinea);
$("btn-buscar-mov").addEventListener("click", buscarMovimientos);

$("form-movimiento").addEventListener("submit", async (evento) => {
    evento.preventDefault();
    const tipo = $("mov-tipo").value;

    const detalles = Array.from(document.querySelectorAll("#lineas-productos .linea")).map((linea) => ({
        productoId: Number(linea.querySelector(".linea-producto").value),
        cantidad: parseInt(linea.querySelector(".linea-cantidad").value, 10),
    }));

    const cuerpo = {
        tipo: tipo,
        bodegaOrigenId: tipo === "ENTRADA" ? null : Number($("mov-origen").value),
        bodegaDestinoId: tipo === "SALIDA" ? null : Number($("mov-destino").value),
        detalles: detalles,
    };

    try {
        const mov = await api("/movimientos", { method: "POST", body: JSON.stringify(cuerpo) });
        await prepararMovimientos();   // refresca el stock mostrado y el historial
        mostrarMensaje("Movimiento #" + mov.id + " registrado (" + mov.tipo + ").");
    } catch (e) { mostrarError(e); }
});

// ============================================================
//  STOCK BAJO, RESUMEN Y AUDITORÍA
// ============================================================

async function cargarStockBajo() {
    try {
        const lista = await api("/productos/stock-bajo");
        pintar("tabla-stock", [
            { titulo: "ID", valor: (p) => p.id },
            { titulo: "Producto", valor: (p) => p.nombre },
            { titulo: "Categoría", valor: (p) => p.categoria },
            { titulo: "Stock", valor: (p) => p.stock },
            { titulo: "Precio", valor: (p) => p.precio },
        ], lista);
    } catch (e) { mostrarError(e); }
}

async function cargarResumen() {
    try {
        const resumen = await api("/reportes/resumen");
        pintar("tabla-stock-bodega", [
            { titulo: "Bodega", valor: (r) => r.bodega },
            { titulo: "Stock total", valor: (r) => r.total },
        ], resumen.stockPorBodega);
        pintar("tabla-mas-movidos", [
            { titulo: "Producto", valor: (r) => r.producto },
            { titulo: "Unidades movidas", valor: (r) => r.totalMovido },
        ], resumen.productosMasMovidos);
    } catch (e) { mostrarError(e); }
}

async function cargarAuditoria() {
    const operacion = $("aud-operacion").value;
    const usuario = $("aud-usuario").value.trim();

    let ruta = "/auditorias";
    if (usuario) ruta = "/auditorias/por-usuario?usuario=" + encodeURIComponent(usuario);
    else if (operacion) ruta = "/auditorias/por-operacion?operacion=" + operacion;

    try {
        let registros = await api(ruta);
        // Si se eligieron usuario y operación a la vez, se filtra la operación aquí
        if (usuario && operacion) registros = registros.filter((a) => a.operacion === operacion);

        pintar("tabla-auditoria", [
            { titulo: "Fecha", valor: (a) => formatearFecha(a.fechaHora) },
            { titulo: "Usuario", valor: (a) => a.usuario },
            { titulo: "Operación", valor: (a) => a.operacion },
            { titulo: "Entidad", valor: (a) => a.entidad },
            { titulo: "Valor anterior", valor: (a) => a.valorAnterior, largo: true },
            { titulo: "Valor nuevo", valor: (a) => a.valorNuevo, largo: true },
        ], registros);
    } catch (e) { mostrarError(e); }
}

$("btn-buscar-aud").addEventListener("click", cargarAuditoria);

// ============================================================
//  SESIÓN Y ARRANQUE
// ============================================================

$("form-login").addEventListener("submit", async (evento) => {
    evento.preventDefault();
    $("login-error").textContent = "";
    try {
        const datos = await api("/auth/login", {
            method: "POST",
            body: JSON.stringify({
                username: $("login-usuario").value,
                password: $("login-clave").value,
            }),
        });
        $("login-clave").value = "";
        mostrarApp(datos);
    } catch (e) {
        $("login-error").textContent = e.message;
    }
});

$("btn-logout").addEventListener("click", async () => {
    try {
        await api("/auth/logout", { method: "POST" });
    } catch (e) {
        // si falla, igual se vuelve a la pantalla de login
    }
    mostrarLogin();
});

document.querySelectorAll("nav button").forEach((b) =>
    b.addEventListener("click", () => cambiarPanel(b.dataset.panel)));

const hoy = new Date().toLocaleDateString("en-CA"); // formato AAAA-MM-DD
$("mov-desde").value = hoy;
$("mov-hasta").value = hoy;

// Si ya hay una sesión abierta, entra directo; si no, muestra el login
api("/auth/me").then(mostrarApp).catch(mostrarLogin);
