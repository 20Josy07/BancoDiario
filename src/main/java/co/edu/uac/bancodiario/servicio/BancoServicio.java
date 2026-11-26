package co.edu.uac.bancodiario.servicio;

import co.edu.uac.bancodiario.modelo.*;
import co.edu.uac.bancodiario.seguridad.Clave;
import co.edu.uac.bancodiario.persistencia.Repositorio;
import java.math.*;
import java.time.*;
import java.util.*;

public class BancoServicio {

    public Datos datos;
    private final Repositorio repo;
    private Usuario sesion;
    private final Map<String, String> tokens = new HashMap<>();

    public BancoServicio(Repositorio r) {
        repo = r;
        datos = r.cargar();
        if (datos.usuarios.isEmpty()) {
            Usuario a = crear("Administrador", "admin@banco.test", "Demo1234", Usuario.Rol.ADMINISTRADOR);
            a.kyc = "Aprobado";
            Usuario s = crear("Tania Demo", "solicitante@banco.test", "Demo1234", Usuario.Rol.SOLICITANTE);
            s.kyc = "Aprobado";
            s.documento = "DEMO-001";
            Usuario p = crear("Inversor Demo", "prestamista@banco.test", "Demo1234", Usuario.Rol.PRESTAMISTA);
            p.kyc = "Aprobado";
            p.saldo = new BigDecimal("5000000");
            guardar();
        }
    }

    private void exigir(boolean b, String m) {
        if (!b) {
            throw new IllegalArgumentException(m);
        }
    }

    private void rol(Usuario.Rol r) {
        exigir(sesion != null && sesion.rol == r, "Acceso no autorizado.");
    }

    private void verificado() {
        exigir(sesion != null && sesion.kyc.equals("Aprobado"), "Debe tener KYC aprobado para operar.");
    }

    public Usuario actual() {
        exigir(sesion != null, "Inicie sesión.");
        return sesion;
    }

    public Usuario usuario(int id) {
        return datos.usuarios.stream().filter(u -> u.id == id).findFirst().orElseThrow();
    }

    /**
     * Asocia la sesión de una petición web con el usuario autenticado (uso
     * exclusivo de la capa web).
     */
    public void fijar(Usuario u) {
        sesion = u;
        actualizarMora();
    }

    private Usuario crear(String n, String c, String h, Usuario.Rol r) {
        int id = datos.id();
        Usuario u = r == Usuario.Rol.SOLICITANTE ? new Solicitante(id, n, c, Clave.hash(h)) : r == Usuario.Rol.PRESTAMISTA ? new Prestamista(id, n, c, Clave.hash(h)) : new Administrador(id, n, c, Clave.hash(h));
        datos.usuarios.add(u);
        return u;
    }

    public void registrar(String n, String c, String h, Usuario.Rol r) {
        exigir(r != Usuario.Rol.ADMINISTRADOR, "No se puede registrar un administrador.");
        exigir(!n.isBlank() && c.matches("[^ @]+@[^ @]+\\.[^ @]+") && h.length() >= 8, "Nombre, correo válido y contraseña de mínimo 8 caracteres requeridos.");
        c = c.trim().toLowerCase(Locale.ROOT);
        final String email = c;
        exigir(datos.usuarios.stream().noneMatch(u -> u.correo.equals(email)), "Correo ya registrado.");
        crear(n.trim(), c, h, r);
        guardar();
    }

    public void registrar(String nombre, String correo, String clave, Usuario.Rol rol, String documento) {
        exigir(!documento.isBlank(), "Cédula requerida.");
        exigir(datos.usuarios.stream().noneMatch(u -> u.documento.equals(documento)),
                "La cédula ya está registrada.");
        registrar(nombre, correo, clave, rol);
        Usuario nuevo = datos.usuarios.stream()
                .filter(u -> u.correo.equalsIgnoreCase(correo.trim())).findFirst().orElseThrow();
        nuevo.documento = documento;
        guardar();
    }

    public void entrar(String c, String h) {
        Usuario u = datos.usuarios.stream().filter(x -> x.correo.equalsIgnoreCase(c.trim()) && Clave.validar(h, x.hash)).findFirst().orElseThrow(() -> new IllegalArgumentException("Credenciales incorrectas."));
        sesion = u;
        actualizarMora();
    }

    public void salir() {
        sesion = null;
    }

    public void guardar() {
        repo.guardar(datos);
    }

    public void aviso(int u, String m) {
        datos.avisos.add(new Notificacion(u, m));
    }

    public void validarKYC(Usuario u, String e) {
        rol(Usuario.Rol.ADMINISTRADOR);
        exigir(e.equals("Aprobado") || e.equals("Rechazado"), "Estado inválido.");
        exigir(!u.documento.isBlank() || u.rol == Usuario.Rol.ADMINISTRADOR, "El usuario debe registrar su documento en Perfil.");
        u.kyc = e;
        datos.validaciones.add(new ValidacionKYC(u.id, sesion.id, e));
        aviso(u.id, "Verificación KYC: " + e);
        guardar();
    }

    public void perfil(String n, String t, String doc, String clave) {
        Usuario u = actual();
        exigir(!n.isBlank(), "Nombre requerido.");
        exigir(!u.kyc.equals("Aprobado") || u.documento.equals(doc), "Documento bloqueado tras aprobar KYC.");
        exigir(clave.isEmpty() || clave.length() >= 8, "Contraseña de mínimo 8 caracteres.");
        u.nombre = n;
        u.telefono = t;
        u.documento = doc;
        if (!clave.isEmpty()) {
            u.hash = Clave.hash(clave);
        }
        guardar();
    }

    public Prestamo solicitar(BigDecimal m, int meses, String d, BigDecimal v, String soporte) {
        rol(Usuario.Rol.SOLICITANTE);
        verificado();
        exigir(m.signum() > 0 && m.compareTo(datos.maximo) <= 0 && meses >= 1 && meses <= 36, "Monto fuera del límite o plazo inválido (1 a 36 meses).");
        exigir(!d.isBlank() && v.signum() > 0, "Garantía y valor positivo obligatorios.");
        Prestamo p = new Prestamo(datos.id(), sesion.id, m, meses, new Garantia(d, v, soporte));
        datos.prestamos.add(p);
        aviso(sesion.id, "Solicitud #" + p.id + " recibida.");
        guardar();
        return p;
    }

    public void revisar(Prestamo p, String riesgo, boolean aprobar, String motivo) {
        rol(Usuario.Rol.ADMINISTRADOR);
        exigir(p.estado.equals("Pendiente"), "Solo solicitudes pendientes.");
        exigir(!aprobar || usuario(p.solicitante).kyc.equals("Aprobado"), "Solicitante sin KYC aprobado.");
        exigir(aprobar || !motivo.isBlank(), "Indique motivo del rechazo.");
        p.riesgo = riesgo;
        p.motivo = motivo;
        p.estado = aprobar ? "Aprobada" : "Rechazada";
        aviso(p.solicitante, "Solicitud #" + p.id + ": " + p.estado + " " + motivo);
        guardar();
    }

    public void invertir(Prestamo p, BigDecimal m) {
        rol(Usuario.Rol.PRESTAMISTA);
        verificado();
        exigir(usuario(p.solicitante).kyc.equals("Aprobado"), "Solicitante bloqueado por KYC.");
        exigir(p.estado.equals("Aprobada") || p.estado.equals("Pendiente de Fondeo"), "Solicitud no disponible.");
        exigir(m.signum() > 0 && m.compareTo(p.monto.subtract(p.fondeado)) <= 0, "Inversión superior al faltante o no positiva.");
        exigir(sesion.saldo.compareTo(m) >= 0, "Saldo insuficiente.");
        sesion.saldo = sesion.saldo.subtract(m);
        p.fondeado = p.fondeado.add(m);
        p.inversiones.add(new Financiamiento(sesion.id, m));
        p.estado = p.fondeado.compareTo(p.monto) == 0 ? "Financiada" : "Pendiente de Fondeo";
        aviso(p.solicitante, "Financiación #" + p.id + ": $" + p.fondeado);
        aviso(sesion.id, "Inversión registrada por $" + m);
        guardar();
    }

    public void generar(Prestamo p) {
        rol(Usuario.Rol.ADMINISTRADOR);
        exigir(p.estado.equals("Financiada") && p.acuerdo == null, "Debe estar financiado y sin acuerdo.");
        p.tasa = datos.tasa;
        BigDecimal total = p.monto.multiply(BigDecimal.ONE.add(p.tasa.multiply(BigDecimal.valueOf(p.meses)).divide(new BigDecimal("100")))).setScale(2, RoundingMode.HALF_UP);
        BigDecimal cuota = total.divide(BigDecimal.valueOf(p.meses), 2, RoundingMode.DOWN);
        StringBuilder t = new StringBuilder("ACUERDO FINANCIERO — DEMOSTRACIÓN\nPréstamo #" + p.id + "\nSolicitante: " + usuario(p.solicitante).nombre + "\nCapital: $" + p.monto + "\nTasa mensual simple: " + p.tasa + "%\nPlazo: " + p.meses + " meses\nGarantía: " + p.garantia.descripcion + "\nTotal a devolver: $" + total + "\n\nCalendario\n");
        for (int i = 1; i <= p.meses; i++) {
            BigDecimal valor = i == p.meses ? total.subtract(cuota.multiply(BigDecimal.valueOf(i - 1))) : cuota;
            Cuota c = new Cuota(i, LocalDate.now().plusMonths(i), valor);
            p.cuotas.add(c);
            t.append(c).append("\n");
        }
        t.append("\nLas fechas son fijas desde la generación. Operaciones simuladas.\nEsta aceptación local no es una firma electrónica certificada.");
        p.acuerdo = new AcuerdoFinanciero(t.toString());
        aviso(p.solicitante, "Acuerdo listo para lectura y aceptación #" + p.id);
        guardar();
    }

    public void aceptar(Prestamo p, boolean firma) {
        rol(Usuario.Rol.SOLICITANTE);
        verificado();
        exigir(p.solicitante == sesion.id && p.estado.equals("Financiada") && p.acuerdo != null && firma, "Acuerdo propio financiado y aceptación obligatoria.");
        p.acuerdo.aceptado = LocalDateTime.now();
        p.estado = "Activo";
        aviso(sesion.id, "Préstamo #" + p.id + " activo.");
        actualizarMora();
        guardar();
    }

    public void pagar(Prestamo p, Cuota c, BigDecimal m) {
        rol(Usuario.Rol.SOLICITANTE);
        verificado();
        exigir(p.solicitante == sesion.id && (p.estado.equals("Activo") || p.estado.equals("En Mora")) && p.cuotas.contains(c), "Pago no autorizado.");
        exigir(m.signum() > 0 && m.compareTo(c.monto.subtract(c.abonado)) <= 0, "Abono excede el saldo de la cuota o no es positivo.");
        c.abonado = c.abonado.add(m);
        datos.pagos.add(new Pago(p.id, c.numero, sesion.id, m));
        BigDecimal interes = m.multiply(p.tasa.multiply(BigDecimal.valueOf(p.meses))).divide(new BigDecimal("100").add(p.tasa.multiply(BigDecimal.valueOf(p.meses))), 12, RoundingMode.HALF_UP);
        BigDecimal distribuido = BigDecimal.ZERO;
        for (int i = 0; i < p.inversiones.size(); i++) {
            Financiamiento f = p.inversiones.get(i);
            BigDecimal parte = i == p.inversiones.size() - 1 ? m.subtract(distribuido) : m.multiply(f.monto).divide(p.monto, 2, RoundingMode.DOWN);
            distribuido = distribuido.add(parte);
            Usuario u = usuario(f.prestamista);
            u.saldo = u.saldo.add(parte);
            aviso(u.id, "Pago recibido #" + p.id + ": $" + parte);
        }
        actualizarMora();
        aviso(sesion.id, "Abono registrado #" + p.id + ": $" + m);
        guardar();
    }

    public void actualizarMora() {
        for (Prestamo p : datos.prestamos) {
            if (p.estado.equals("Activo") || p.estado.equals("En Mora")) {
                String nuevo = p.cuotas.stream().allMatch(c -> c.estado().equals("Pagada")) ? "Pagado" : p.cuotas.stream().anyMatch(c -> c.estado().equals("Atrasada")) ? "En Mora" : "Activo";
                if (!p.estado.equals(nuevo)) {
                    p.estado = nuevo;
                    aviso(p.solicitante, "Préstamo #" + p.id + ": " + nuevo);
                }
            }
        }
        guardar();
    }

    public void pqr(String tipo, String texto) {
        exigir(!texto.isBlank(), "Describa su solicitud.");
        datos.tickets.add(new PQR(datos.id(), actual().id, tipo, texto));
        guardar();
    }

    public void responder(PQR p, String texto, String estado) {
        rol(Usuario.Rol.ADMINISTRADOR);
        exigir(!texto.isBlank(), "Respuesta requerida.");
        p.respuesta = texto;
        p.estado = estado;
        aviso(p.usuario, "Respuesta PQR #" + p.id + ": " + texto);
        guardar();
    }

    public void calificar(Prestamo p, int destino, int estrellas, String texto) {
        Usuario u = actual();
        exigir(p.estado.equals("Pagado") && estrellas >= 1 && estrellas <= 5, "Préstamo debe estar pagado; estrellas 1 a 5.");
        boolean autorInversor = p.inversiones.stream().anyMatch(f -> f.prestamista == u.id), destInversor = p.inversiones.stream().anyMatch(f -> f.prestamista == destino);
        exigir((u.id == p.solicitante && destInversor) || (autorInversor && destino == p.solicitante), "Solo se califica a la contraparte.");
        exigir(datos.comentarios.stream().noneMatch(c -> c.prestamo == p.id && c.autor == u.id && c.destinatario == destino), "Ya calificó a esta contraparte.");
        datos.comentarios.add(new Comentario(p.id, u.id, destino, estrellas, texto));
        guardar();
    }

    public double scoring(int id) {
        return datos.comentarios.stream().filter(c -> c.destinatario == id).mapToInt(c -> c.estrellas).average().orElse(0);
    }

    public void configurar(BigDecimal tasa, BigDecimal max) {
        rol(Usuario.Rol.ADMINISTRADOR);
        exigir(tasa.signum() >= 0 && tasa.compareTo(new BigDecimal("10")) <= 0 && max.signum() > 0, "Tasa entre 0 y 10 y máximo positivo.");
        datos.tasa = tasa;
        datos.maximo = max;
        guardar();
    }

    public String recuperar(String correo) {
        Usuario u = datos.usuarios.stream().filter(x -> x.correo.equalsIgnoreCase(correo)).findFirst().orElseThrow(() -> new IllegalArgumentException("Correo no registrado."));
        String token = UUID.randomUUID().toString();
        tokens.put(token, u.correo + "|" + Instant.now().plusSeconds(600).toEpochMilli());
        return token;
    }

    public void restablecer(String token, String clave) {
        exigir(clave.length() >= 8, "Contraseña de mínimo 8 caracteres.");
        String v = tokens.get(token);
        exigir(v != null, "Token inválido.");
        String[] p = v.split("\\|");
        exigir(Long.parseLong(p[1]) > System.currentTimeMillis(), "Token vencido.");
        Usuario u = datos.usuarios.stream().filter(x -> x.correo.equals(p[0])).findFirst().orElseThrow();
        u.hash = Clave.hash(clave);
        tokens.remove(token);
        guardar();
    }

    public BigDecimal ganancias(Prestamo p, int usuario) {
        BigDecimal participacion = p.inversiones.stream().filter(f -> f.prestamista == usuario).map(f -> f.monto).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (p.tasa == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal pagos = datos.pagos.stream().filter(x -> x.prestamo == p.id).map(x -> x.monto).reduce(BigDecimal.ZERO, BigDecimal::add);
        return pagos.multiply(p.tasa.multiply(BigDecimal.valueOf(p.meses))).divide(new BigDecimal("100").add(p.tasa.multiply(BigDecimal.valueOf(p.meses))), 12, RoundingMode.HALF_UP).multiply(participacion).divide(p.monto, 2, RoundingMode.HALF_UP);
    }
}
