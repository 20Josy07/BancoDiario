/* ====== Banco Diario · Lógica de la interfaz web (microservicios) ====== */
"use strict";

// ---------- Microservicios ----------
const MS1 = "http://localhost:8081";   // ms-usuarios-kyc
const MS2 = "http://localhost:8082";   // ms-prestamos-pagos
const MS3 = "http://localhost:8083";   // ms-soporte-interacciones

// ---------- Ruteo por operación ----------
const RUTA = {
    // MS Usuarios (autenticación y usuario)
    login:      [MS1,"login"], registro:[MS1,"registro"], logout:    [MS1,"logout"],
    perfil:     [MS1,"perfil"], recuperar:[MS1,"recuperar"], restablecer:[MS1,"restablecer"],
    estado:     [MS1,"estado"], kyc:     [MS1,"kyc"], configurar: [MS1,"configurar"],
    avisosLeer: [MS1,"avisos-leer"],
    // MS Prestamos (préstamos e inversiones)
    solicitar:  [MS2,"solicitar"], revisar:[MS2,"revisar"], invertir:[MS2,"invertir"],
    fondear:    [MS2,"fondear"], generar:[MS2,"generar"], aceptar:  [MS2,"aceptar"],
    pagar:      [MS2,"pagar"], detalle:  [MS2,"detalle"], calificar:[MS2,"calificar"],
    reporte:    [MS2,"reporte"], soporte:[MS2,"soporte"],
    // MS Soporte (PQR y notificaciones)
    pqr:        [MS3,"pqr"], responder:  [MS3,"pqr/responder"],
    scoring:    [MS3,"scoring"], notificacion:[MS3,"notificacion"],
    notifListar:[MS3,"notificacion/listar"], notifLeer:[MS3,"notificacion/leer"],
};

// ---------- Utilidades ----------
const $ = (sel) => document.querySelector(sel);

function normalizarNombre(nombre) {
    const val = String(nombre ?? "").trim();
    if (val.toLowerCase() === "tania demo") return "Solicitante Demo";
    return val;
}

function toast(mensaje, esError = false) {
    const t = document.createElement("div");
    t.className = "toast" + (esError ? " error" : "");
    t.textContent = mensaje;
    $("#toasts").appendChild(t);
    setTimeout(() => t.remove(), 4200);
}

async function api(operacion, datos = {}) {
    const entry = RUTA[operacion];
    if (!entry) throw new Error("Operación desconocida: " + operacion);
    const [base, ruta] = entry;
    if (typeof E !== "undefined" && E && E.usuario) {
        if (datos.usuario === undefined) datos.usuario = E.usuario.id;
        if (datos.usuarioNombre === undefined) datos.usuarioNombre = E.usuario.nombre;
        if (datos.solicitante === undefined) datos.solicitante = E.usuario.id;
        if (datos.prestamista === undefined) datos.prestamista = E.usuario.id;
        if (datos.autor === undefined) datos.autor = E.usuario.id;
    }
    const cuerpo = Object.entries(datos)
            .map(([k, v]) => encodeURIComponent(k) + "=" + encodeURIComponent(v))
            .join("&");
    const headers = {"Content-Type": "application/x-www-form-urlencoded; charset=UTF-8"};
    const token = sessionStorage.getItem("banco_token");
    if (token) headers["Authorization"] = "Bearer " + token;
    const r = await fetch(base + "/api/" + ruta, {method: "POST", headers, body: cuerpo});
    const j = await r.json().catch(() => ({}));
    if (!r.ok)
        throw new Error(j.error || "Error de comunicación con el servidor.");
    return j;
}

// ---------- Agregador de estado global ----------
async function obtenerEstado() {
    const token = sessionStorage.getItem("banco_token");
    if (!token) throw new Error("No hay sesión activa");
    const headers = {
        "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8",
        "Authorization": "Bearer " + token,
    };
    const userR = await fetch(MS1 + "/api/estado", {method: "POST", headers});
    if (!userR.ok) {
        sessionStorage.removeItem("banco_token");
        throw new Error("Sesión expirada");
    }
    const userData = await userR.json();
    const rawUsuario = userData.usuario || userData;
    const usuario = {...rawUsuario, nombre: normalizarNombre(rawUsuario.nombre)};
    const usuarios = (userData.usuarios || [usuario]).map((u) => ({
        ...u,
        nombre: normalizarNombre(u.nombre),
    }));

    const [loansR, soporteR] = await Promise.all([
        fetch(MS2 + "/api/todos", {method: "POST", headers}),
        fetch(MS3 + "/api/estado", {method: "POST", headers, body: "usuario=" + encodeURIComponent(usuario.id)}),
    ]);
    const loansData = await loansR.json().catch(() => ({}));
    const soporteData = await soporteR.json().catch(() => ({}));

    const rawPrestamos = Array.isArray(loansData) ? loansData : (loansData.prestamos || []);
    const prestamos = rawPrestamos.map((p) => ({
        ...p,
        solicitanteNombre: normalizarNombre(p.solicitanteNombre),
        inversiones: Array.isArray(p.inversiones)
            ? p.inversiones.map((inv) => ({...inv, nombre: normalizarNombre(inv.nombre)}))
            : [],
    }));
    const parametros = loansData.parametros || {tasa: 2.5, maximo: 10000000};
    const rawTickets = Array.isArray(soporteData) ? soporteData : (soporteData.tickets || []);
    const tickets = rawTickets.map((t) => ({
        ...t,
        usuarioNombre: normalizarNombre(t.usuarioNombre),
    }));
    const avisos = Array.isArray(soporteData.avisos) ? soporteData.avisos : [];

    return {usuario, usuarios, prestamos, tickets, avisos, parametros};
}

function fmt(n) {
    return "$" + Number(n || 0).toLocaleString("es-CO", {maximumFractionDigits: 0});
}

function esc(s) {
    return String(s ?? "").replace(/[&<>"']/g, (c) => ({
            "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
        }[c]));
}

function iniciales(nombre) {
    return normalizarNombre(nombre)
        .split(/\s+/)
        .filter(Boolean)
        .slice(0, 2)
        .map((p) => p[0].toUpperCase())
        .join("") || "BD";
}

function etiqueta(estado) {
    const clases = {
        "Aprobada": "aprobada", "Activa": "aprobada", "Aprobado": "aprobada",
        "Pagado": "aprobada", "Pagada": "aprobada", "Cerrado": "aprobada",
        "Rechazada": "Rechazada", "Rechazado": "Rechazada",
        "En Mora": "mora", "En Proceso": "fondeo", "Pendiente de Fondeo": "fondeo",
        "Financiada": "fondeo",
        "Pendiente": "neutral", "Abierto": "neutral", "Atrasada": "neutral", "Sin evaluar": "neutral",
    };
    return `<span class="etiqueta ${clases[estado] || ""}">${esc(estado)}</span>`;
}

// ---------- Modal ----------
const modal = $("#modal");

function abrirModal(titulo, htmlCuerpo, botones = []) {
    modal.innerHTML = `
    <div class="modal-cabecera">
      <h3>${esc(titulo)}</h3>
      <button class="btn-mini" data-cerrar>✕ Cerrar</button>
    </div>
    <div class="modal-cuerpo">${htmlCuerpo}</div>
    ${botones.length ? `<div class="modal-pie">${botones.map((b, i) =>
            `<button class="${b.clase || "btn"}" data-boton="${i}">${esc(b.texto)}</button>`).join("")}</div>` : ""}`;
    modal.querySelectorAll("[data-cerrar]").forEach((x) => x.onclick = () => modal.close());
    botones.forEach((b, i) => {
        const el = modal.querySelector(`[data-boton="${i}"]`);
        if (el)
            el.onclick = async () => {
                try {
                    if (b.accion)
                        await b.accion();
                    if (b.cierra !== false)
                        modal.close();
                } catch (e) {
                    toast(e.message, true);
                }
            };
    });
    modal.showModal();
}

// ---------- Estado global ----------
let E = null;
let pestana = "resumen";
let filaSeleccionada = null;

// ---------- Navegación entre pantallas ----------
function mostrarPantalla(nombre) {
    ["acceso", "registro", "recuperar", "app"].forEach((p) => $("#" + p).classList.add("oculto"));
    $("#" + nombre).classList.remove("oculto");
}

function mostrarPanel(nombre) {
    const clave = String(nombre || "").toLowerCase();
    const panel = document.querySelector(`section[data-panel="${clave}"]`) ||
            document.querySelector('section[data-panel="resumen"]');
    if (!panel)
        return;
    pestana = panel.dataset.panel;
    document.querySelectorAll("main > section").forEach((s) => s.classList.add("panel-oculto"));
    panel.classList.remove("panel-oculto");
    document.querySelectorAll("#menu button").forEach((b) =>
        b.classList.toggle("activo", b.dataset.panel === pestana));
}

// ---------- Arranque ----------
async function arranque() {
    if (localStorage.getItem("banco_tema") === "oscuro") {
        document.body.classList.add("tema-oscuro");
    }
    try {
        const es = await obtenerEstado();
        E = es;
        entrarApp(es);
    } catch {
        mostrarPantalla("acceso");
    }
}

function entrarApp(estado) {
    E = estado;
    mostrarPantalla("app");
    construirMenu();
    pintarTodo();
    mostrarPanel("resumen");
}

function construirMenu() {
    const u = E.usuario;
    const items = [["Resumen", "resumen"]];
    items.push([u.rol === "PRESTAMISTA" ? "Marketplace y cartera" : "Préstamos", "prestamos"]);
    if (u.rol === "ADMINISTRADOR")
        items.push(["Validación KYC", "kyc"], ["Configuración", "config"]);
    items.push(["Perfil", "perfil"], ["Notificaciones", "avisos"], ["PQR", "pqr"]);
    $("#menu").innerHTML = items.map(([texto, panel]) =>
            `<button data-panel="${panel}">${esc(texto)}</button>`).join("");
    $("#menu").querySelectorAll("button").forEach((b) => b.onclick = () => mostrarPanel(b.dataset.panel));
}

function pintarTodo() {
    const u = E.usuario;
    $("#hdr-usuario").textContent = `${u.nombre} · ${u.rol}`;
    $("#btn-campana").classList.toggle("con-nuevas", E.avisos.some((a) => !a.leida));
    pintarResumen();
    pintarPrestamos();
    pintarKyc();
    pintarConfig();
    pintarPerfil();
    pintarAvisos();
    pintarPqr();
}

async function recargar() {
    try {
        const es = await obtenerEstado();
        E = es;
        pintarTodo();
    } catch (e) {
        toast(e.message, true);
    }
}

// ---------- Resumen ----------
function pintarResumen() {
    const u = E.usuario;
    $("#saludo").textContent = "Bienvenido, " + u.nombre;

    // Acción principal contextual en el banner
    const heroCta = $("#hero-cta");
    if (u.rol === "SOLICITANTE") {
        heroCta.innerHTML = `<button class="btn" id="hero-btn-solicitar">+ Nueva solicitud</button>`;
        $("#hero-btn-solicitar").onclick = mostrarFormularioSolicitud;
    } else if (u.rol === "PRESTAMISTA") {
        heroCta.innerHTML = `<button class="btn" id="hero-btn-market">Explorar Marketplace →</button>`;
        $("#hero-btn-market").onclick = () => mostrarPanel("prestamos");
    } else {
        heroCta.innerHTML = `<button class="btn" id="hero-btn-admin">Gestionar solicitudes →</button>`;
        $("#hero-btn-admin").onclick = () => mostrarPanel("prestamos");
    }

    const activos = E.prestamos.filter((p) => p.estado === "Activo" || p.estado === "En Mora").length;
    const tarjetas = [
        ["🛡", "Verificación KYC", u.kyc],
        ["📄", "Solicitudes visibles", String(E.prestamos.length)],
        ["⭐", "Confiabilidad", u.scoring ? `${u.scoring} / 5.0` : "Sin calificaciones"],
    ];
    if (u.rol === "PRESTAMISTA")
        tarjetas.push(["💰", "Saldo disponible", fmt(u.saldo)]);
    else
        tarjetas.push(["📈", "Préstamos activos", String(activos)]);

    $("#indicadores").innerHTML = tarjetas.map(([ico, n, v]) => `
        <div class="indicador">
            <div class="indicador-icono">${ico}</div>
            <div>
                <div class="nombre">${esc(n)}</div>
                <div class="valor">${esc(v)}</div>
            </div>
        </div>`).join("");

    $("#btn-ganancias").classList.toggle("oculto", u.rol !== "PRESTAMISTA");

    // Vista previa reciente de préstamos y avisos
    const ultimosPrestamos = E.prestamos.slice(0, 4);
    $("#resumen-prestamos").innerHTML = ultimosPrestamos.length
        ? ultimosPrestamos.map((p) => `
            <div class="mini-item">
                <div>
                    <b>#${p.id} · ${esc(p.solicitanteNombre)}</b>
                    <div class="chico">${fmt(p.monto)} · ${p.meses} meses</div>
                </div>
                ${etiqueta(p.estado)}
            </div>`).join("")
        : `<div class="chico">No hay préstamos registrados aún.</div>`;

    const ultimosAvisos = E.avisos.slice(0, 4);
    $("#resumen-avisos").innerHTML = ultimosAvisos.length
        ? ultimosAvisos.map((a) => `
            <div class="mini-item">
                <div style="flex:1">${esc(a.mensaje)}</div>
                <span class="chico">${esc(a.fecha)}</span>
            </div>`).join("")
        : `<div class="chico">Sin notificaciones recientes.</div>`;
}

// ---------- Préstamos / Marketplace ----------
function seleccionPrestamo(id) {
    filaSeleccionada = id;
    document.querySelectorAll("#tabla-prestamos tbody tr").forEach((tr) =>
        tr.classList.toggle("seleccionada", Number(tr.dataset.id) === id));
    const p = E.prestamos.find((x) => x.id === id);
    const banner = $("#seleccion-banner");
    if (banner && p) {
        banner.innerHTML = `✅ Préstamo seleccionado: <b>#${p.id}</b> · Solicitante: <b>${esc(p.solicitanteNombre)}</b> · Capital: <b>${fmt(p.monto)}</b> (${esc(p.estado)})`;
    }
}

function prestamoSeleccionado() {
    const p = E.prestamos.find((x) => x.id === filaSeleccionada);
    if (!p)
        throw new Error("Seleccione una fila de la tabla primero.");
    return p;
}

function pintarPrestamos() {
    const u = E.usuario;
    $("#titulo-prestamos").textContent = u.rol === "PRESTAMISTA" ? "Marketplace y cartera" : "Préstamos";
    $("#desc-prestamos").textContent = u.rol === "PRESTAMISTA"
            ? "Solicitudes aprobadas disponibles para financiar y seguimiento de tu cartera"
            : "Gestiona tus solicitudes, acuerdos financieros y abonos";

    const botones = [];
    botones.push(["Ver detalle / acuerdo", () => verDetalle(prestamoSeleccionado()), "btn-sec"]);
    if (u.rol === "SOLICITANTE") {
        botones.push(["+ Nueva solicitud", mostrarFormularioSolicitud, "btn"]);
        botones.push(["Aceptar acuerdo", () => aceptarAcuerdo(prestamoSeleccionado()), "btn-sec"]);
        botones.push(["Registrar abono", () => registrarAbono(prestamoSeleccionado()), "btn-sec"]);
    }
    if (u.rol === "PRESTAMISTA") {
        botones.push(["Financiar", () => financiar(prestamoSeleccionado()), "btn"]);
        botones.push(["Reporte gráfico", verGanancias, "btn-sec"]);
    }
    if (u.rol === "ADMINISTRADOR") {
        botones.push(["✓ Aprobar", () => revisar(true), "btn"]);
        botones.push(["✕ Rechazar", () => revisar(false), "btn-sec"]);
        botones.push(["Generar acuerdo", () => generarAcuerdo(prestamoSeleccionado()), "btn-sec"]);
        botones.push(["Reporte de mora", exportarMora, "btn-sec"]);
    }
    if (u.rol !== "ADMINISTRADOR")
        botones.push(["⭐ Calificar", () => calificar(prestamoSeleccionado()), "btn-sec"]);

    $("#acciones-prestamos").innerHTML = botones.map(([t, , clase], i) =>
            `<button class="${clase}" data-i="${i}">${esc(t)}</button>`).join("");
    $("#acciones-prestamos").querySelectorAll("button").forEach((b, i) =>
        b.onclick = async () => {
            try {
                await botones[i][1]();
            } catch (e) {
                toast(e.message, true);
            }
        });

    aplicarFiltrosPrestamos();
}

function aplicarFiltrosPrestamos() {
    const texto = ($("#filtro-buscar")?.value || "").trim().toLowerCase();
    const estadoFiltro = $("#filtro-estado")?.value || "";

    const filtrados = E.prestamos.filter((p) => {
        const coincideEstado = !estadoFiltro || p.estado === estadoFiltro;
        const coincideTexto = !texto ||
            String(p.id).includes(texto) ||
            String(p.solicitanteNombre || "").toLowerCase().includes(texto);
        return coincideEstado && coincideTexto;
    });

    const columnas = ["ID", "Solicitante", "Capital", "Fondeo", "Plazo", "Estado", "Riesgo", "Acción rápida"];
    const filas = filtrados.map((p) => {
        const pct = p.monto > 0 ? Math.min(100, Math.round((Number(p.fondeado) / Number(p.monto)) * 100)) : 0;
        const celdaFondeo = `
            <div class="fondeo-celda">
                <div>${fmt(p.fondeado)} <span class="chico">(${pct}%)</span></div>
                <div class="fondeo-barra"><div class="fondeo-fill" style="width:${pct}%"></div></div>
            </div>`;
        return [
            `#${p.id}`,
            esc(p.solicitanteNombre),
            `<b>${fmt(p.monto)}</b>`,
            celdaFondeo,
            `${p.meses} m`,
            etiqueta(p.estado),
            esc(p.riesgo),
            `<button type="button" class="btn-mini" data-ver-detalle="${p.id}">Detalle</button>`
        ];
    });

    pintarTabla($("#tabla-prestamos"), columnas, filas, filtrados.map((p) => p.id));

    if (filaSeleccionada && filtrados.some((p) => p.id === filaSeleccionada)) {
        seleccionPrestamo(filaSeleccionada);
    }

    $("#tabla-prestamos").querySelectorAll("[data-ver-detalle]").forEach((btn) => {
        btn.onclick = async (ev) => {
            ev.stopPropagation();
            const id = Number(btn.dataset.verDetalle);
            seleccionPrestamo(id);
            const p = E.prestamos.find((x) => x.id === id);
            if (p) {
                try {
                    await verDetalle(p);
                } catch (e) {
                    toast(e.message, true);
                }
            }
        };
    });
}

function pintarTabla(tabla, columnas, filas, ids) {
    if (!filas.length) {
        tabla.innerHTML = `<tbody><tr><td class="sin-datos">No hay registros disponibles con los criterios actuales.</td></tr></tbody>`;
        return;
    }
    tabla.innerHTML = `<thead><tr>${columnas.map((c) => `<th>${c}</th>`).join("")}</tr></thead>
    <tbody>${filas.map((f, i) => `<tr data-id="${ids ? ids[i] : ""}">${f.map((c) => `<td>${c}</td>`).join("")}</tr>`).join("")}</tbody>`;
    tabla.querySelectorAll("tbody tr").forEach((tr) => tr.onclick = () => {
            if (ids)
                seleccionPrestamo(Number(tr.dataset.id));
        });
}

async function verDetalle(p) {
    const j = await api("detalle", {prestamo: p.id});
    const esAdmin = E.usuario.rol === "ADMINISTRADOR";
    abrirModal(`Detalle del préstamo #${p.id}`, j.html, esAdmin && p.garantiaDescripcion !== "" ? [
        {texto: "Ver soporte de garantía", clase: "btn", accion: () => abrirSoporte(p), cierra: false},
    ] : []);
}

async function abrirSoporte(p) {
    try {
        const j = await api("soporte", {prestamo: p.id});
        const url = `data:${j.tipo};base64,${j.datos}`;
        window.open(url, "_blank");
    } catch (e) {
        toast(e.message, true);
    }
}

function mostrarFormularioSolicitud() {
    const tasa = Number(E?.parametros?.tasa || 2.5);
    abrirModal("Nueva solicitud de préstamo", `
    <div class="fila-2">
      <div class="campo"><label>Monto COP (sin puntos)</label><input id="sol-monto" type="number" min="50000" step="50000" value="1000000"></div>
      <div class="campo"><label>Plazo en meses (1 a 36)</label><input id="sol-meses" type="number" min="1" max="36" value="3"></div>
    </div>
    <div class="simulador-cuota" id="simulador-cuota"></div>
    <div class="campo"><label>Descripción de la garantía</label><input id="sol-desc" placeholder="Ej: Computador portátil MacBook Air"></div>
    <div class="campo"><label>Valor comercial estimado de la garantía (COP)</label><input id="sol-valor" type="number" step="50000" value="1500000"></div>
    <p class="ayuda">Tasa vigente configurada: <b>${tasa}% mensual simple</b> · Máximo permitido: <b>${fmt(E?.parametros?.maximo || 10000000)}</b>.</p>`, [
        {texto: "Enviar solicitud", clase: "btn", accion: async () => {
                const j = await api("solicitar", {
                    monto: $("#sol-monto").value, meses: $("#sol-meses").value,
                    descripcion: $("#sol-desc").value, valorGarantia: $("#sol-valor").value,
                });
                toast(j.mensaje);
                await recargar();
            }},
    ]);

    const actualizarSimulador = () => {
        const monto = Math.max(0, Number($("#sol-monto")?.value || 0));
        const meses = Math.max(1, Number($("#sol-meses")?.value || 1));
        const total = monto * (1 + (tasa / 100) * meses);
        const cuota = total / meses;
        const box = $("#simulador-cuota");
        if (box) {
            box.innerHTML = `
                <span>Cuota mensual estimada: <b>${fmt(cuota)}</b></span>
                <span>Total estimado (${meses} m): <b>${fmt(total)}</b></span>`;
        }
    };
    $("#sol-monto").oninput = actualizarSimulador;
    $("#sol-meses").oninput = actualizarSimulador;
    actualizarSimulador();
}

function aceptarAcuerdo(p) {
    if (!p.tieneAcuerdo)
        throw new Error("El administrador debe generar primero el acuerdo financiero.");
    abrirModal(`Aceptar acuerdo #${p.id}`, `
    <p class="ayuda">Acuerdo financiero generado para el préstamo #${p.id}:</p>
    <pre>Cargando acuerdo…</pre>`, []);
    api("detalle", {prestamo: p.id}).then((j) => {
        const doc = modal.querySelector(".modal-cuerpo pre");
        if (doc)
            doc.textContent = (j.html.match(/<pre>([\s\S]*?)<\/pre>/) || [, "Sin acuerdo"])[1];
    }).catch(() => {
    });
    const pie = document.createElement("div");
    pie.className = "modal-pie";
    pie.innerHTML = `<div class="izq"><label class="verificacion"><input type="checkbox" id="ac-firma">
    He leído y acepto los términos del acuerdo financiero</label></div>
    <button class="btn" id="ac-aceptar">Firmar y aceptar</button>`;
    modal.appendChild(pie);
    pie.querySelector("#ac-aceptar").onclick = async () => {
        try {
            if (!pie.querySelector("#ac-firma").checked)
                throw new Error("Debe marcar la casilla de aceptación.");
            const j = await api("aceptar", {prestamo: p.id, firmar: "true"});
            toast(j.mensaje);
            modal.close();
            await recargar();
        } catch (e) {
            toast(e.message, true);
        }
    };
}

async function registrarAbono(p) {
    const pendientes = p.cuotas.filter((c) => c.estado !== "Pagada");
    if (!pendientes.length)
        throw new Error("Este préstamo no tiene cuotas pendientes.");
    const opciones = pendientes.map((c) =>
            `<option value="${c.numero}">Cuota ${c.numero} · ${c.fecha} · saldo ${fmt(c.monto - c.abonado)} (${c.estado})</option>`).join("");
    abrirModal(`Registrar abono #${p.id}`, `
    <div class="campo"><label>Cuota a abonar</label><select id="ab-cuota">${opciones}</select></div>
    <div class="campo"><label>Valor del abono COP</label><input id="ab-monto" type="number" placeholder="Sin separadores de miles" value="${Math.round(pendientes[0].monto - pendientes[0].abonado)}"></div>`, [
        {texto: "Registrar pago", clase: "btn", accion: async () => {
                const j = await api("pagar", {prestamo: p.id, cuota: $("#ab-cuota").value, monto: $("#ab-monto").value});
                toast(j.mensaje);
                await recargar();
            }},
    ]);
}

async function financiar(p) {
    const faltante = p.monto - p.fondeado;
    abrirModal(`Financiar préstamo #${p.id}`, `
    <p class="ayuda">Faltante por financiar: <b>${fmt(faltante)}</b> · Tu saldo disponible: <b>${fmt(E.usuario.saldo)}</b></p>
    <div class="campo"><label>Monto a invertir COP</label><input id="inv-monto" type="number" value="${faltante}"></div>`, [
        {texto: "Confirmar inversión", clase: "btn", accion: async () => {
                const j = await api("invertir", {prestamo: p.id, monto: $("#inv-monto").value});
                toast(j.mensaje);
                await recargar();
            }},
    ]);
}

function revisar(aprobar) {
    const p = prestamoSeleccionado();
    if (aprobar) {
        abrirModal(`Aprobar solicitud #${p.id}`, `
      <div class="campo"><label>Clasificación de riesgo crediticio</label>
        <select id="rev-riesgo"><option>Bajo</option><option>Medio</option><option>Alto</option></select></div>`, [
            {texto: "Aprobar solicitud", clase: "btn", accion: async () => {
                    await api("revisar", {prestamo: p.id, aprobar: "true", riesgo: $("#rev-riesgo").value});
                    toast("Solicitud aprobada.");
                    await recargar();
                }},
        ]);
    } else {
        abrirModal(`Rechazar solicitud #${p.id}`, `
      <div class="campo"><label>Motivo del rechazo</label><textarea id="rev-motivo" placeholder="Indique la razón del rechazo..."></textarea></div>`, [
            {texto: "Rechazar solicitud", clase: "btn", accion: async () => {
                    await api("revisar", {prestamo: p.id, aprobar: "false", riesgo: "Sin evaluar", motivo: $("#rev-motivo").value});
                    toast("Solicitud rechazada.");
                    await recargar();
                }},
        ]);
    }
}

async function generarAcuerdo(p) {
    const j = await api("generar", {prestamo: p.id});
    toast(j.mensaje);
    await recargar();
}

async function exportarMora() {
    await recargarMora();
}

async function recargarMora() {
    const j = await api("reporte", {});
    descargarArchivo("mora.csv", j.mora, "text/csv");
}

function descargarArchivo(nombre, contenido, tipo) {
    const url = URL.createObjectURL(new Blob(["\uFEFF" + contenido], {type: tipo + ";charset=utf-8"}));
    const a = document.createElement("a");
    a.href = url;
    a.download = nombre;
    a.click();
    URL.revokeObjectURL(url);
}

async function verGanancias() {
    const propias = E.prestamos.filter((p) => p.inversiones.some((f) => f.prestamista === E.usuario.id));
    if (!propias.length)
        throw new Error("Aún no tienes inversiones registradas.");
    const max = Math.max(1, ...propias.map((p) => Number(p.ganancia)));
    const html = `<div class="grafico">${propias.map((p) => `
    <div class="barra-item"><span>#${p.id}</span>
      <div class="barra-pista"><div class="barra-relleno" style="width:${Math.max(4, (p.ganancia / max) * 100)}%"></div></div>
      <span><b>${fmt(p.ganancia)}</b></span></div>`).join("")}</div>`;
    abrirModal("Ganancias cobradas por préstamo (COP)", html);
}

function calificar(p) {
    if (p.estado !== "Pagado")
        throw new Error("Solo se pueden calificar préstamos en estado Pagado.");
    const u = E.usuario;
    let destinos;
    if (u.id === p.solicitante) {
        destinos = [...new Map(p.inversiones.map((f) => [f.prestamista, normalizarNombre(f.nombre)])).entries()];
    } else {
        destinos = [[p.solicitante, normalizarNombre(p.solicitanteNombre)]];
    }
    if (!destinos.length)
        throw new Error("No hay contrapartes disponibles para calificar.");
    abrirModal(`Calificar préstamo #${p.id}`, `
    <div class="campo"><label>Contraparte</label>
      <select id="cal-destino">${destinos.map(([id, nombre]) => `<option value="${id}">${esc(nombre)}</option>`).join("")}</select></div>
    <div class="campo"><label>Calificación (1 a 5 estrellas)</label>
      <select id="cal-estrellas">${[5, 4, 3, 2, 1].map((n) => `<option value="${n}">${"★".repeat(n)} (${n})</option>`).join("")}</select></div>
    <div class="campo"><label>Comentario (opcional)</label><textarea id="cal-texto"></textarea></div>`, [
        {texto: "Enviar calificación", clase: "btn", accion: async () => {
                const j = await api("calificar", {
                    prestamo: p.id, destino: $("#cal-destino").value,
                    estrellas: $("#cal-estrellas").value, texto: $("#cal-texto").value,
                });
                toast(j.mensaje);
                await recargar();
            }},
    ]);
}

// ---------- KYC ----------
function pintarKyc() {
    const columnas = ["ID", "Nombre", "Correo", "Documento", "Estado KYC", "Acciones"];
    const filas = E.usuarios.filter((u) => u.rol !== "ADMINISTRADOR").map((u) => [
            u.id,
            `<b>${esc(u.nombre)}</b>`,
            esc(u.correo),
            esc(u.documento),
            etiqueta(u.kyc),
            `<button class="btn-mini" data-kyc="${u.id}" data-estado="Aprobado">✓ Aprobar</button>
             <button class="btn-mini" data-kyc="${u.id}" data-estado="Rechazado" style="background:var(--peligro);color:#fff">✕ Rechazar</button>`,
        ]);
    pintarTabla($("#tabla-kyc"), columnas, filas, null);
    $("#tabla-kyc").querySelectorAll("[data-kyc]").forEach((b) => b.onclick = async () => {
            try {
                await api("kyc", {usuario: b.dataset.kyc, estado: b.dataset.estado});
                toast("Estado KYC actualizado.");
                await recargar();
            } catch (e) {
                toast(e.message, true);
            }
        });
}

// ---------- Configuración ----------
function pintarConfig() {
    if (E.usuario.rol !== "ADMINISTRADOR")
        return;
    $("#cfg-tasa").value = E.parametros.tasa;
    $("#cfg-maximo").value = E.parametros.maximo;
}

// ---------- Perfil ----------
function pintarPerfil() {
    const u = E.usuario;
    $("#pf-avatar").textContent = iniciales(u.nombre);
    $("#pf-titulo-nombre").textContent = u.nombre;
    $("#pf-correo").value = u.correo;
    $("#pf-nombre").value = u.nombre;
    $("#pf-telefono").value = u.telefono;
    $("#pf-documento").value = u.documento;
    $("#pf-documento").disabled = u.kyc === "Aprobado";
    $("#pf-kyc").textContent = u.kyc;
}

// ---------- Avisos ----------
function pintarAvisos() {
    const cont = $("#lista-avisos");
    if (!E.avisos.length) {
        cont.innerHTML = `<div class="sin-datos">No tienes notificaciones pendientes.</div>`;
        return;
    }
    cont.innerHTML = E.avisos.map((a) => `
    <div class="aviso ${a.leida ? "leida" : ""}">
      <span class="nueva" style="${a.leida ? "visibility:hidden" : ""}"></span>
      <span class="texto">${esc(a.mensaje)}</span>
      <span class="fecha">${esc(a.fecha)}</span>
      ${a.leida ? "" : `<button class="btn-mini" data-leer="${a.id}">Marcar leída</button>`}
    </div>`).join("");
    cont.querySelectorAll("[data-leer]").forEach((b) => b.onclick = async () => {
            try {
                await api("avisosLeer", {id: b.dataset.leer});
                await recargar();
            } catch (e) {
                toast(e.message, true);
            }
        });
}

// ---------- PQR ----------
function pintarPqr() {
    const cont = $("#lista-pqr");
    if (!E.tickets.length) {
        cont.innerHTML = `<div class="sin-datos">No hay tickets PQR registrados.</div>`;
        return;
    }
    const esAdmin = E.usuario.rol === "ADMINISTRADOR";
    cont.innerHTML = E.tickets.map((t) => `
    <div class="pqr-item">
      <div class="detalle">
        <div class="cabecera">#${t.id} · ${esc(t.tipo)} · ${etiqueta(t.estado)} <span class="chico">(${esc(t.usuarioNombre)} · ${esc(t.fecha)})</span></div>
        <div class="texto">${esc(t.texto)}</div>
        ${t.respuesta ? `<div class="pqr-respuesta"><b>Respuesta oficial:</b> ${esc(t.respuesta)}</div>` : ""}
      </div>
      ${esAdmin && t.estado !== "Cerrado" ? `<button class="btn-mini" data-responder="${t.id}">Responder</button>` : ""}
    </div>`).join("");
    cont.querySelectorAll("[data-responder]").forEach((b) => b.onclick = () => {
            const t = E.tickets.find((x) => x.id === Number(b.dataset.responder));
            abrirModal(`Responder PQR #${t.id}`, `
      <div class="campo"><label>Respuesta</label><textarea id="pqr-resp"></textarea></div>
      <div class="campo"><label>Nuevo estado</label>
        <select id="pqr-estado"><option>En Proceso</option><option>Cerrado</option></select></div>`, [
                {texto: "Enviar respuesta", clase: "btn", accion: async () => {
                        await api("responder", {ticket: t.id, respuesta: $("#pqr-resp").value, estadoPqr: $("#pqr-estado").value});
                        toast("Respuesta enviada.");
                        await recargar();
                    }},
            ]);
        });
}

// ---------- Eventos ----------
function conectarEventos() {
    // Alternar tema claro / oscuro
    document.querySelectorAll("[data-toggle-tema]").forEach((btn) => {
        btn.onclick = () => {
            const oscuro = document.body.classList.toggle("tema-oscuro");
            localStorage.setItem("banco_tema", oscuro ? "oscuro" : "claro");
        };
    });

    // Autocompletar credenciales demo
    document.querySelectorAll("[data-demo]").forEach((pill) => {
        pill.onclick = () => {
            $("#login-correo").value = pill.dataset.demo;
            $("#login-clave").value = "Demo1234";
            toast(`Credenciales cargadas: ${pill.dataset.demo}`);
        };
    });

    // Mostrar / ocultar contraseña
    $("#btn-ver-clave").onclick = () => {
        const inp = $("#login-clave");
        inp.type = inp.type === "password" ? "text" : "password";
    };

    $("#form-login").onsubmit = async (e) => {
        e.preventDefault();
        try {
            const j = await api("login", {correo: $("#login-correo").value, clave: $("#login-clave").value});
            sessionStorage.setItem("banco_token", j.token);
            const es = await obtenerEstado();
            E = es;
            entrarApp(es);
        } catch (err) {
            toast(err.message, true);
        }
    };

    $("#btn-ir-registro").onclick = () => mostrarPantalla("registro");
    $("#btn-ir-recuperar").onclick = () => mostrarPantalla("recuperar");
    $("#btn-regreso-login").onclick = () => mostrarPantalla("acceso");
    $("#btn-rec-regreso").onclick = () => mostrarPantalla("acceso");

    $("#form-registro").onsubmit = async (e) => {
        e.preventDefault();
        try {
            const nombres = $("#reg-nombres").value.trim(), apellidos = $("#reg-apellidos").value.trim();
            const cedula = $("#reg-cedula").value.trim();
            if (!nombres || !apellidos || !cedula)
                throw new Error("Complete nombres, apellidos y cédula.");
            if (!$("#reg-terminos").checked)
                throw new Error("Debe aceptar los términos.");
            const j = await api("registro", {
                nombre: nombres + " " + apellidos, correo: $("#reg-correo").value,
                clave: $("#reg-clave").value, rol: document.querySelector("input[name=reg-rol]:checked").value,
                documento: cedula,
            });
            toast(j.mensaje);
            $("#form-registro").reset();
            mostrarPantalla("acceso");
        } catch (err) {
            toast(err.message, true);
        }
    };

    $("#form-recuperar").onsubmit = async (e) => {
        e.preventDefault();
        try {
            const j = await api("recuperar", {correo: $("#rec-correo").value});
            $("#rec-token").textContent = j.token;
            $("#form-restablecer").classList.remove("oculto");
            toast("Código generado. Válido por 10 minutos.");
        } catch (err) {
            toast(err.message, true);
        }
    };

    $("#form-restablecer").onsubmit = async (e) => {
        e.preventDefault();
        try {
            const j = await api("restablecer", {token: $("#rec-token").textContent, clave: $("#rec-clave").value});
            toast(j.mensaje);
            $("#form-restablecer").classList.add("oculto");
            mostrarPantalla("acceso");
        } catch (err) {
            toast(err.message, true);
        }
    };

    $("#btn-salir").onclick = async () => {
        try {
            await api("logout");
        } catch {
        }
        sessionStorage.removeItem("banco_token");
        E = null;
        mostrarPantalla("acceso");
    };

    $("#btn-actualizar").onclick = async () => {
        try {
            await recargar();
            toast("Información actualizada.");
        } catch (e) {
            toast(e.message, true);
        }
    };

    $("#btn-campana").onclick = () => mostrarPanel("avisos");
    $("#btn-ver-todos-prestamos").onclick = () => mostrarPanel("prestamos");
    $("#btn-ver-todos-avisos").onclick = () => mostrarPanel("avisos");

    $("#filtro-buscar").oninput = aplicarFiltrosPrestamos;
    $("#filtro-estado").onchange = aplicarFiltrosPrestamos;

    $("#btn-leer-todas").onclick = async () => {
        try {
            await api("avisosLeer", {});
            await recargar();
        } catch (e) {
            toast(e.message, true);
        }
    };

    $("#btn-reporte-csv").onclick = async () => {
        try {
            const j = await api("reporte");
            descargarArchivo("reporte-banco.csv", j.csv, "text/csv");
        } catch (e) {
            toast(e.message, true);
        }
    };

    $("#btn-imprimir").onclick = async () => {
        try {
            const j = await api("reporte");
            const v = window.open("", "_blank");
            v.document.write(`<pre style="font-family:Consolas,monospace">${esc(j.csv)}</pre>`);
            v.document.close();
            v.print();
        } catch (e) {
            toast(e.message, true);
        }
    };

    $("#btn-ganancias").onclick = async () => {
        try {
            await verGanancias();
        } catch (e) {
            toast(e.message, true);
        }
    };

    $("#btn-configurar").onclick = async () => {
        try {
            const j = await api("configurar", {tasa: $("#cfg-tasa").value, maximo: $("#cfg-maximo").value});
            toast(j.mensaje);
            await recargar();
        } catch (e) {
            toast(e.message, true);
        }
    };

    $("#btn-perfil").onclick = async () => {
        try {
            const j = await api("perfil", {
                nombre: $("#pf-nombre").value, telefono: $("#pf-telefono").value,
                documento: $("#pf-documento").value, clave: $("#pf-clave").value,
            });
            toast(j.mensaje);
            $("#pf-clave").value = "";
            await recargar();
        } catch (e) {
            toast(e.message, true);
        }
    };

    $("#btn-nuevo-pqr").onclick = () => {
        abrirModal("Nuevo ticket PQR", `
      <div class="campo"><label>Tipo de solicitud</label>
        <select id="npqr-tipo"><option>Petición</option><option>Queja</option><option>Reclamo</option></select></div>
      <div class="campo"><label>Describa detalladamente su caso</label><textarea id="npqr-texto" required></textarea></div>`, [
            {texto: "Enviar ticket", clase: "btn", accion: async () => {
                    const j = await api("pqr", {tipo: $("#npqr-tipo").value, texto: $("#npqr-texto").value});
                    toast(j.mensaje);
                    await recargar();
                }},
        ]);
    };
}

document.addEventListener("DOMContentLoaded", () => {
    conectarEventos();
    arranque();
});