package ec.edu.monster.controladores;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.CuentaRegresiva;
import ec.edu.monster.modelos.data.Amortizacion;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.data.LineaFactura;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.PagoQr;
import ec.edu.monster.modelos.data.Pasajero;
import ec.edu.monster.modelos.data.Reserva;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sugerencia;
import ec.edu.monster.modelos.data.Tramo;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.repositorios.SoapErrores;
import ec.edu.monster.modelos.servicios.ErrorWeb;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.web.AplicacionWeb;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.xml.ws.WebServiceException;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/** Flujo web del carrito de compra: inicio de tramos, pasajeros, mapa de asientos, retención y extensión. */
@WebServlet("/carrito")
public class CarritoController extends WebController {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        AplicacionWeb app = AplicacionWeb.de(req.getSession());
        if ("estado-qr".equals(req.getParameter("paso"))) {
            estadoPagoQr(req, resp, app);
            return;
        }
        CarritoControlador ctrl = app.crearCarritoControlador();
        try {
            if (req.getParameter("ida") != null && !req.getParameter("ida").isBlank()) {
                iniciarDesdeParametros(req, resp, app, ctrl);
                return;
            }
            if (ctrl.actual() != null) {
                Resultado<Carrito> consulta = ctrl.consultar();
                if (!manejarSesionOVencimiento(req, resp, consulta)) {
                    return;
                }
            }
            Carrito carrito = ctrl.actual();
            if (carrito == null) {
                // revisado y aprobado por Marcos Escobar
                if (CarritoControlador.RESERVA_VENCIDA.equals(req.getAttribute("error"))) {
                    ir(req, resp, "/vuelos?vencida=1");
                    return;
                }
                ir(req, resp, "/vuelos");
                return;
            }
            String paso = req.getParameter("paso");
            if (paso == null || paso.isBlank()) {
                ir(req, resp, CarritoWeb.destinoRetomar(carrito));
                return;
            }
            switch (paso) {
                case "pasajeros" -> mostrarPasajeros(req, resp, app, ctrl, null);
                case "asientos" -> mostrarAsientos(req, resp, ctrl, req.getParameter("vuelo"));
                case "pago" -> mostrarPago(req, resp, app, ctrl);
                default -> ir(req, resp, CarritoWeb.destinoRetomar(carrito));
            }
        } catch (ErrorWeb | WebServiceException e) {
            if (mostrarError(req, resp, e)) {
                vista(req, resp, "carrito-pasajeros");
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        AplicacionWeb app = AplicacionWeb.de(req.getSession());
        CarritoControlador ctrl = app.crearCarritoControlador();
        String accion = req.getParameter("accion");
        try {
            switch (accion == null ? "" : accion) {
                case "iniciar" -> iniciarDesdeParametros(req, resp, app, ctrl);
                case "pasajeros" -> guardarPasajeros(req, resp, app, ctrl);
                case "sugerir" -> sugerirYAsignar(req, resp, ctrl);
                case "asignar" -> asignarAsientos(req, resp, ctrl);
                case "simular" -> mostrarPago(req, resp, app, ctrl);
                case "pagar" -> pagar(req, resp, app, ctrl);
                case "extender" -> extender(req, resp, app, ctrl);
                case "cancelar" -> cancelar(req, resp, ctrl);
                default -> ir(req, resp, "/carrito");
            }
        } catch (ErrorWeb | WebServiceException e) {
            if (mostrarError(req, resp, e)) {
                mostrarPasajeros(req, resp, app, ctrl, app.getCarrito().getBorrador());
            }
        }
    }

    // revisado y aprobado por Marcos Escobar
    private void iniciarDesdeParametros(HttpServletRequest req, HttpServletResponse resp,
                                        AplicacionWeb app, CarritoControlador ctrl)
            throws IOException, ServletException {
        int idIda = BusquedaWeb.leerEntero(req.getParameter("ida"), -1);
        if (idIda <= 0) {
            req.setAttribute("error", "Seleccione un vuelo válido para iniciar el carrito");
            ir(req, resp, "/vuelos");
            return;
        }
        List<Integer> ids = new ArrayList<>();
        ids.add(idIda);
        String regStr = req.getParameter("regreso");
        if (regStr != null && !regStr.isBlank()) {
            int idRegreso = BusquedaWeb.leerEntero(regStr, -1);
            if (idRegreso > 0) {
                ids.add(idRegreso);
            }
        }
        Resultado<List<Vuelo>> catalogo = app.getVueloRepositorio().catalogo(null, null, null);
        if (!catalogo.isExito()) {
            req.setAttribute("error", catalogo.getMensaje());
            ir(req, resp, "/vuelos");
            return;
        }
        Map<Integer, Vuelo> porId = new HashMap<>();
        for (Vuelo v : catalogo.getDatos()) {
            porId.put(v.getId(), v);
        }
        List<Vuelo> seleccionados = new ArrayList<>();
        for (Integer id : ids) {
            Vuelo v = porId.get(id);
            if (v == null) {
                req.setAttribute("error", "Vuelo no Disponible");
                ir(req, resp, "/vuelos");
                return;
            }
            seleccionados.add(v);
        }
        Resultado<Carrito> resultado = ctrl.iniciar(seleccionados);
        if (!manejarSesionOVencimiento(req, resp, resultado)) {
            return;
        }
        if (!resultado.isExito()) {
            req.setAttribute("error", resultado.getMensaje());
            mostrarPasajeros(req, resp, app, ctrl, null);
            return;
        }
        ir(req, resp, CarritoWeb.destinoRetomar(resultado.getDatos()));
    }

    // revisado y aprobado por Marcos Escobar
    private void guardarPasajeros(HttpServletRequest req, HttpServletResponse resp,
                                  AplicacionWeb app, CarritoControlador ctrl)
            throws IOException, ServletException {
        int cantidad = BusquedaWeb.leerEntero(req.getParameter("cantidad"), 1);
        List<FormularioPasajero> formularios = CarritoWeb.leerPasajeros(cantidad, req::getParameter);
        app.getCarrito().setBorrador(formularios);

        Resultado<Carrito> resultado = ctrl.registrarPasajeros(formularios);
        if (!manejarSesionOVencimiento(req, resp, resultado)) {
            return;
        }
        if (!resultado.isExito()) {
            req.setAttribute("error", resultado.getMensaje());
            mostrarPasajeros(req, resp, app, ctrl, formularios);
            return;
        }
        app.getCarrito().setBorrador(null);
        ir(req, resp, "/carrito?paso=asientos");
    }

    // revisado y aprobado por Marcos Escobar
    private void sugerirYAsignar(HttpServletRequest req, HttpServletResponse resp, CarritoControlador ctrl)
            throws IOException, ServletException {
        int idVuelo = BusquedaWeb.leerEntero(req.getParameter("vuelo"), -1);
        boolean preferente = "1".equals(req.getParameter("preferente"));
        Resultado<Sugerencia> sugerencia = ctrl.sugerir(idVuelo, preferente);
        if (!manejarSesionOVencimiento(req, resp, sugerencia)) {
            return;
        }
        if (!sugerencia.isExito()) {
            req.setAttribute("error", sugerencia.getMensaje());
            mostrarAsientos(req, resp, ctrl, String.valueOf(idVuelo));
            return;
        }
        Resultado<Carrito> asignado = ctrl.asignar(idVuelo, sugerencia.getDatos().getAsignaciones());
        if (!manejarSesionOVencimiento(req, resp, asignado)) {
            return;
        }
        if (!asignado.isExito()) {
            req.setAttribute("error", asignado.getMensaje());
            mostrarAsientos(req, resp, ctrl, String.valueOf(idVuelo));
            return;
        }
        String aviso = sugerencia.getDatos().getAviso();
        if (aviso != null && !aviso.isBlank()) {
            req.setAttribute("aviso", aviso);
        } else {
            req.setAttribute("aviso", "Asientos sugeridos retenidos correctamente.");
        }
        mostrarAsientos(req, resp, ctrl, String.valueOf(idVuelo));
    }

    // revisado y aprobado por Marcos Escobar
    private void asignarAsientos(HttpServletRequest req, HttpServletResponse resp, CarritoControlador ctrl)
            throws IOException, ServletException {
        int idVuelo = BusquedaWeb.leerEntero(req.getParameter("vuelo"), -1);
        Carrito carrito = ctrl.actual();
        if (carrito == null) {
            ir(req, resp, "/vuelos");
            return;
        }
        Map<Integer, String> asignaciones = CarritoWeb.leerAsignaciones(carrito, req::getParameter);
        if (asignaciones.size() < carrito.pasajerosConAsiento().size()) {
            req.setAttribute("error", "Asigne un asiento a cada pasajero");
            mostrarAsientos(req, resp, ctrl, String.valueOf(idVuelo));
            return;
        }
        Resultado<Carrito> resultado = ctrl.asignar(idVuelo, asignaciones);
        if (!manejarSesionOVencimiento(req, resp, resultado)) {
            return;
        }
        if (!resultado.isExito()) {
            req.setAttribute("error", resultado.getMensaje());
            mostrarAsientos(req, resp, ctrl, String.valueOf(idVuelo));
            return;
        }
        req.setAttribute("aviso", "Asientos retenidos correctamente.");
        mostrarAsientos(req, resp, ctrl, String.valueOf(idVuelo));
    }

    // revisado y aprobado por Marcos Escobar
    private void extender(HttpServletRequest req, HttpServletResponse resp,
                          AplicacionWeb app, CarritoControlador ctrl)
            throws IOException, ServletException {
        Resultado<Carrito> resultado = ctrl.extender();
        if (!manejarSesionOVencimiento(req, resp, resultado)) {
            return;
        }
        if (!resultado.isExito()) {
            req.setAttribute("error", resultado.getMensaje());
        } else {
            req.setAttribute("aviso", "Reserva extendida correctamente.");
        }
        String paso = req.getParameter("paso");
        if ("pasajeros".equals(paso)) {
            mostrarPasajeros(req, resp, app, ctrl, app.getCarrito().getBorrador());
        } else if ("pago".equals(paso)) {
            mostrarPago(req, resp, app, ctrl);
        } else {
            mostrarAsientos(req, resp, ctrl, req.getParameter("vuelo"));
        }
    }

    // revisado y aprobado por Marcos Escobar: vista previa del desglose, IVA, moneda de referencia y crédito
    private void mostrarPago(HttpServletRequest req, HttpServletResponse resp,
                             AplicacionWeb app, CarritoControlador ctrl)
            throws IOException, ServletException {
        Carrito carrito = ctrl.actual();
        if (carrito == null) {
            ir(req, resp, "/vuelos");
            return;
        }
        if (!carrito.isListoParaPagar()) {
            req.setAttribute("error", "Asigne un asiento a cada pasajero");
            mostrarAsientos(req, resp, ctrl, null);
            return;
        }
        prepararCabecera(req, ctrl, carrito, "pago", null);

        String formaStr = req.getParameter("formaPago");
        FormaPago forma = "CREDITO".equalsIgnoreCase(formaStr) ? FormaPago.CREDITO : FormaPago.CONTADO;
        int plazo = BusquedaWeb.leerEntero(req.getParameter("plazo"), SoapConfig.PLAZO_MINIMO);
        String moneda = req.getParameter("moneda");
        if (moneda == null || moneda.isBlank()) {
            moneda = "USD";
        } else {
            moneda = moneda.trim().toUpperCase();
        }

        List<String> monedas = List.of(SoapConfig.MONEDAS);
        Resultado<List<String>> monedasRes = app.getConversionRepositorio().monedas();
        if (monedasRes.isExito() && monedasRes.getDatos() != null && !monedasRes.getDatos().isEmpty()) {
            monedas = monedasRes.getDatos();
        }
        if (!monedas.contains(moneda)) {
            moneda = "USD";
        }

        if (forma == FormaPago.CREDITO) {
            Resultado<Amortizacion> amortRes = ctrl.amortizacion(plazo);
            if (amortRes.isExito()) {
                Amortizacion a = amortRes.getDatos();
                req.setAttribute("amortizacion", a);
                req.setAttribute("valorCuotaTexto", Formato.precio(a.getValorCuota()));
                req.setAttribute("totalInteresTexto", Formato.precio(a.totalInteres()));
                req.setAttribute("totalPagadoTexto", Formato.precio(a.totalPagado()));
            } else {
                req.setAttribute("error", amortRes.getMensaje());
            }
        }

        if (!"USD".equals(moneda)) {
            Resultado<Conversion> convRes = ctrl.equivalente(moneda);
            if (!manejarSesionOVencimiento(req, resp, convRes)) {
                return;
            }
            if (convRes.isExito()) {
                Conversion c = convRes.getDatos();
                req.setAttribute("conversion", c);
                req.setAttribute("totalReferenciaTexto", Formato.importe(c.getConvertido(), moneda));
                req.setAttribute("tasaTexto", Formato.tasa(c.getTasa()));
                Amortizacion a = (Amortizacion) req.getAttribute("amortizacion");
                if (a != null && a.getValorCuota() != null) {
                    BigDecimal eqCuota = Reserva.equivalente(a.getValorCuota(), c.getTasa(), moneda);
                    req.setAttribute("cuotaEquivalenteTexto", Formato.importe(eqCuota, moneda));
                }
            } else {
                req.setAttribute("aviso", convRes.getMensaje());
            }
        }

        Map<Integer, String> bases = new HashMap<>();
        Map<Integer, String> descuentos = new HashMap<>();
        Map<Integer, String> recargos = new HashMap<>();
        Map<Integer, String> subtotales = new HashMap<>();
        Map<Integer, String> clases = new HashMap<>();
        Map<Integer, String> tipos = new HashMap<>();
        for (LineaFactura linea : carrito.getLineas()) {
            bases.put(linea.getLinea(), Formato.precio(linea.getTarifaBase()));
            descuentos.put(linea.getLinea(), Formato.precio(linea.getDescuento()));
            recargos.put(linea.getLinea(), Formato.precio(linea.getRecargo()));
            subtotales.put(linea.getLinea(), Formato.precio(linea.getSubtotal()));
            clases.put(linea.getLinea(), FacturaWeb.etiquetaClase(linea.getClase()));
            tipos.put(linea.getLinea(), FacturaWeb.etiquetaTipo(linea.getTipo()));
        }

        req.setAttribute("formaPago", forma.name());
        req.setAttribute("metodoContado", req.getParameter("metodoContado"));
        req.setAttribute("plazo", plazo);
        req.setAttribute("moneda", moneda);
        req.setAttribute("monedas", monedas);
        req.setAttribute("plazoMinimo", SoapConfig.PLAZO_MINIMO);
        req.setAttribute("plazoMaximo", SoapConfig.PLAZO_MAXIMO);
        req.setAttribute("subtotalTexto", Formato.precio(carrito.getSubtotal()));
        req.setAttribute("ivaTexto", Formato.precio(carrito.getIva()));
        req.setAttribute("totalTexto", Formato.precio(carrito.getTotal()));
        req.setAttribute("basesLineas", bases);
        req.setAttribute("descuentosLineas", descuentos);
        req.setAttribute("recargosLineas", recargos);
        req.setAttribute("subtotalesLineas", subtotales);
        req.setAttribute("clasesLineas", clases);
        req.setAttribute("tiposLineas", tipos);
        vista(req, resp, "carrito-pago");
    }

    // revisado y aprobado por Marcos Escobar: paga el carrito con idempotencia preservada en CarritoServicio
    private void pagar(HttpServletRequest req, HttpServletResponse resp,
                       AplicacionWeb app, CarritoControlador ctrl)
            throws IOException, ServletException {
        FormaPago forma = "CREDITO".equalsIgnoreCase(req.getParameter("formaPago"))
                ? FormaPago.CREDITO : FormaPago.CONTADO;
        int plazo = forma == FormaPago.CREDITO
                ? BusquedaWeb.leerEntero(req.getParameter("plazo"), 0) : 0;
        String moneda = req.getParameter("moneda");
        if (moneda == null || moneda.isBlank()) {
            moneda = "USD";
        } else {
            moneda = moneda.trim().toUpperCase();
        }
        if (forma == FormaPago.CONTADO) {
            String metodo = req.getParameter("metodoContado");
            if ("DEUNA".equals(metodo)) {
                mostrarPagoQr(req, resp, app, ctrl, moneda);
                return;
            }
            if (!"EFECTIVO".equals(metodo)) {
                req.setAttribute("error", "Elige Efectivo o De una para pagar al contado.");
                mostrarPago(req, resp, app, ctrl);
                return;
            }
        }
        Resultado<Factura> resultado = ctrl.pagar(forma, plazo, moneda);
        if (!manejarSesionOVencimiento(req, resp, resultado)) {
            return;
        }
        if (!resultado.isExito() || resultado.getDatos() == null) {
            req.setAttribute("error", resultado.getMensaje());
            mostrarPago(req, resp, app, ctrl);
            return;
        }
        ir(req, resp, "/factura?numero=" + resultado.getDatos().getNumero());
    }

    private void mostrarPagoQr(HttpServletRequest req, HttpServletResponse resp, AplicacionWeb app,
                               CarritoControlador ctrl, String moneda) throws IOException, ServletException {
        Carrito carrito = ctrl.actual();
        if (carrito == null) {
            ir(req, resp, "/vuelos");
            return;
        }
        Resultado<PagoQr> resultado = app.getCarritoRepositorio().generarPagoQr(app.getSesion().getToken(),
                carrito.getId(), moneda);
        if (!manejarSesionOVencimiento(req, resp, resultado)) {
            return;
        }
        if (!resultado.isExito()) {
            req.setAttribute("error", resultado.getMensaje());
            mostrarPago(req, resp, app, ctrl);
            return;
        }
        PagoQr pago = resultado.getDatos();
        if (pago.pagado() && pago.factura() != null) {
            ir(req, resp, facturaQr(app, carrito.getId(), pago.factura()));
            return;
        }
        if (pago.imagen() == null) {
            req.setAttribute("error", "La respuesta del pago QR está incompleta.");
            mostrarPago(req, resp, app, ctrl);
            return;
        }
        resp.setHeader("Cache-Control", "no-store");
        req.setAttribute("imagenPagoQr", Base64.getEncoder().encodeToString(pago.imagen()));
        req.setAttribute("totalQr", Formato.precio(pago.total()));
        req.setAttribute("idQr", carrito.getId());
        vista(req, resp, "carrito-pago-qr");
    }

    private void estadoPagoQr(HttpServletRequest req, HttpServletResponse resp, AplicacionWeb app)
            throws IOException {
        resp.setHeader("Cache-Control", "no-store");
        resp.setContentType("text/plain;charset=UTF-8");
        String id = req.getParameter("id");
        Resultado<PagoQr> resultado = app.getCarritoRepositorio().consultarPagoQr(app.getSesion().getToken(), id);
        if (!resultado.isExito()) {
            String mensaje = resultado.getMensaje();
            int estado = switch (mensaje) {
                case SoapErrores.SIN_SERVIDOR, SoapErrores.NO_DISPONIBLE, SoapErrores.RESPUESTA_INCOMPLETA ->
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE;
                default -> HttpServletResponse.SC_CONFLICT;
            };
            resp.setStatus(resultado.isSesionExpirada() ? HttpServletResponse.SC_UNAUTHORIZED : estado);
            resp.getWriter().write(resultado.getMensaje());
            return;
        }
        PagoQr pago = resultado.getDatos();
        if (!pago.pagado() || pago.factura() == null) {
            resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return;
        }
        resp.getWriter().write(req.getContextPath() + facturaQr(app, id, pago.factura()));
    }

    private String facturaQr(AplicacionWeb app, String id, Factura factura) {
        Carrito actual = app.getCarrito().getCarrito();
        if (actual != null && actual.getId().equals(id)) {
            app.getCarrito().setUltimaCompra(factura);
            app.getCarrito().limpiar();
        }
        return "/factura?numero=" + factura.getNumero();
    }

    // revisado y aprobado por Marcos Escobar
    private void cancelar(HttpServletRequest req, HttpServletResponse resp, CarritoControlador ctrl)
            throws IOException {
        ctrl.cancelar();
        ir(req, resp, "/inicio?cancelada=1");
    }

    // revisado y aprobado por Marcos Escobar
    private void mostrarPasajeros(HttpServletRequest req, HttpServletResponse resp,
                                  AplicacionWeb app, CarritoControlador ctrl,
                                  List<FormularioPasajero> borrador)
            throws ServletException, IOException {
        Carrito carrito = ctrl.actual();
        if (carrito == null) {
            ir(req, resp, "/vuelos");
            return;
        }
        prepararCabecera(req, ctrl, carrito, "pasajeros", null);
        List<FormularioPasajero> filas = borrador;
        if (filas == null || filas.isEmpty()) {
            if (!carrito.getPasajeros().isEmpty()) {
                filas = desdeCarrito(carrito.getPasajeros());
            } else {
                int total = app.getViaje().getSolicitud() != null
                        ? app.getViaje().getSolicitud().getPasajeros().total() : 1;
                filas = crearVacios(total);
            }
        }
        String cantidadParam = req.getParameter("cantidad");
        if (cantidadParam != null && !cantidadParam.isBlank() && borrador == null) {
            int deseada = Math.max(1, Math.min(9, BusquedaWeb.leerEntero(cantidadParam, filas.size())));
            List<FormularioPasajero> ajustada = new ArrayList<>(filas);
            while (ajustada.size() < deseada) {
                ajustada.add(new FormularioPasajero("", null, "", null, null, false));
            }
            if (ajustada.size() > deseada) {
                ajustada = new ArrayList<>(ajustada.subList(0, deseada));
            }
            filas = ajustada;
        }
        req.setAttribute("formularios", filas);
        req.setAttribute("cantidad", filas.size());
        req.setAttribute("primerVuelo", carrito.getTramos().isEmpty() ? null
                : Formato.fechaCorta(ctrl.primerVuelo()));
        vista(req, resp, "carrito-pasajeros");
    }

    // revisado y aprobado por Marcos Escobar
    private void mostrarAsientos(HttpServletRequest req, HttpServletResponse resp,
                                 CarritoControlador ctrl, String vueloParam)
            throws ServletException, IOException {
        Carrito carrito = ctrl.actual();
        if (carrito == null || carrito.getPasajeros().isEmpty()) {
            ir(req, resp, "/carrito?paso=pasajeros");
            return;
        }
        int idVuelo = elegirVuelo(carrito, BusquedaWeb.leerEntero(vueloParam, -1));
        Tramo tramoActual = carrito.tramo(idVuelo);
        if (tramoActual == null && !carrito.getTramos().isEmpty()) {
            tramoActual = carrito.getTramos().get(0);
            idVuelo = tramoActual.getVuelo().getId();
        }
        prepararCabecera(req, ctrl, carrito, "asientos", idVuelo);

        Resultado<MapaAvion> mapaRes = ctrl.mapa(idVuelo);
        if (!manejarSesionOVencimiento(req, resp, mapaRes)) {
            return;
        }
        if (!mapaRes.isExito()) {
            req.setAttribute("error", mapaRes.getMensaje());
            vista(req, resp, "carrito-asientos");
            return;
        }
        MapaAvion mapa = mapaRes.getDatos();
        String letras = mapa.getLetras();
        int colIzq = mapa.columnasIzquierda();
        List<String> letrasIzq = new ArrayList<>();
        List<String> letrasDer = new ArrayList<>();
        for (int i = 0; i < letras.length(); i++) {
            String letra = String.valueOf(letras.charAt(i));
            if (i < colIzq) {
                letrasIzq.add(letra);
            } else {
                letrasDer.add(letra);
            }
        }
        BigDecimal pct = mapa.getRecargoPreferente() == null
                ? BigDecimal.ZERO : mapa.getRecargoPreferente().multiply(new BigDecimal("100"));

        req.setAttribute("tramoActual", tramoActual);
        req.setAttribute("mapa", mapa);
        req.setAttribute("filasMapa", CarritoWeb.construirFilas(mapa));
        req.setAttribute("letrasIzq", letrasIzq);
        req.setAttribute("letrasDer", letrasDer);
        req.setAttribute("recargoPorcentaje", pct.stripTrailingZeros().toPlainString());
        req.setAttribute("pasajerosConAsiento", carrito.pasajerosConAsiento());
        req.setAttribute("asignacionesActuales", tramoActual.getAsignaciones());
        req.setAttribute("adultosConInfante", carrito.adultosConInfante());
        req.setAttribute("totalTexto", Formato.precio(carrito.getTotal()));
        vista(req, resp, "carrito-asientos");
    }

    private void prepararCabecera(HttpServletRequest req, CarritoControlador ctrl,
                                  Carrito carrito, String paso, Integer idVuelo) {
        long segundos = ctrl.segundosRestantes();
        Map<Integer, String> salidasTramos = new HashMap<>();
        for (Tramo t : carrito.getTramos()) {
            salidasTramos.put(t.getVuelo().getId(), Formato.fechaHora(t.getVuelo().getSalida()));
        }
        req.setAttribute("carrito", carrito);
        req.setAttribute("paso", paso);
        req.setAttribute("vueloActualId", idVuelo);
        req.setAttribute("segundosRestantes", segundos);
        req.setAttribute("tiempoTexto", CuentaRegresiva.texto(segundos));
        req.setAttribute("enAviso", CuentaRegresiva.enAviso(segundos));
        req.setAttribute("puedeExtender", CarritoWeb.puedeExtender(carrito, segundos));
        req.setAttribute("salidasTramos", salidasTramos);
        if (carrito.getAviso() != null && !carrito.getAviso().isBlank() && req.getAttribute("aviso") == null) {
            req.setAttribute("aviso", carrito.getAviso());
        }
    }

    private boolean manejarSesionOVencimiento(HttpServletRequest req, HttpServletResponse resp,
                                              Resultado<?> resultado) throws IOException {
        if (resultado.isSesionExpirada()) {
            AplicacionWeb.cerrarSesion(req.getSession());
            req.getSession().invalidate();
            ir(req, resp, "/login?vencida=1");
            return false;
        }
        if (!resultado.isExito() && CarritoControlador.RESERVA_VENCIDA.equals(resultado.getMensaje())) {
            req.setAttribute("error", CarritoControlador.RESERVA_VENCIDA);
        }
        return true;
    }

    private int elegirVuelo(Carrito carrito, int solicitado) {
        if (solicitado > 0 && carrito.tramo(solicitado) != null) {
            return solicitado;
        }
        int necesarios = carrito.pasajerosConAsiento().size();
        for (Tramo t : carrito.getTramos()) {
            if (t.getAsignaciones().size() < necesarios) {
                return t.getVuelo().getId();
            }
        }
        return carrito.getTramos().get(0).getVuelo().getId();
    }

    private List<FormularioPasajero> desdeCarrito(List<Pasajero> pasajeros) {
        List<FormularioPasajero> lista = new ArrayList<>();
        for (Pasajero p : pasajeros) {
            ec.edu.monster.modelos.enums.TipoDocumento doc = "PASAPORTE".equalsIgnoreCase(p.getTipoDocumento())
                    ? ec.edu.monster.modelos.enums.TipoDocumento.PASAPORTE
                    : ec.edu.monster.modelos.enums.TipoDocumento.CEDULA;
            lista.add(new FormularioPasajero(p.getNombres(), doc, p.getNumeroDocumento(),
                    p.getFechaNacimiento(), p.getAcompanante(), p.esTitular()));
        }
        return lista;
    }

    private List<FormularioPasajero> crearVacios(int total) {
        List<FormularioPasajero> lista = new ArrayList<>();
        for (int i = 0; i < Math.max(1, Math.min(total, 9)); i++) {
            lista.add(new FormularioPasajero("", ec.edu.monster.modelos.enums.TipoDocumento.CEDULA,
                    "", null, null, i == 0));
        }
        return lista;
    }
}
