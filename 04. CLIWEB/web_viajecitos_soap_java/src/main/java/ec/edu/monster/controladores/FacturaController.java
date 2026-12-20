package ec.edu.monster.controladores;

import ec.edu.monster.controlador.MisViajesControlador;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.LineaFactura;
import ec.edu.monster.modelos.data.Reserva;
import ec.edu.monster.modelos.data.Resultado;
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
import java.util.HashMap;
import java.util.Map;

// revisado y aprobado por Marcos Escobar: usa MisViajesControlador para PNR, desglose, pases y próximas/pasadas
@WebServlet({"/factura", "/compras"})
public class FacturaController extends WebController {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        boolean historial = "/compras".equals(req.getServletPath());
        AplicacionWeb app = AplicacionWeb.de(req.getSession());
        MisViajesControlador ctrl = app.crearMisViajesControlador();
        try {
            if (historial) {
                if (!cargarHistorial(req, resp, ctrl)) {
                    return;
                }
            } else {
                if (!cargarFactura(req, resp, ctrl)) {
                    return;
                }
            }
        } catch (ErrorWeb | WebServiceException e) {
            if (!mostrarError(req, resp, e)) {
                return;
            }
        }
        vista(req, resp, historial ? "compras" : "factura");
    }

    private boolean cargarHistorial(HttpServletRequest req, HttpServletResponse resp,
                                    MisViajesControlador ctrl) throws IOException {
        Resultado<MisViajesControlador.Viajes> res = ctrl.listar();
        if (res.isSesionExpirada()) {
            AplicacionWeb.cerrarSesion(req.getSession());
            req.getSession().invalidate();
            ir(req, resp, "/login?vencida=1");
            return false;
        }
        if (!res.isExito()) {
            req.setAttribute("error", res.getMensaje());
            return true;
        }
        MisViajesControlador.Viajes viajes = res.getDatos();
        Map<Long, String> salidas = new HashMap<>();
        Map<Long, String> totales = new HashMap<>();
        Map<Long, String> pagos = new HashMap<>();
        for (Factura f : viajes.getProximos()) {
            salidas.put(f.getNumero(), Formato.fechaHora(f.getSalida()));
            totales.put(f.getNumero(), Formato.precio(f.getTotal()));
            pagos.put(f.getNumero(), FacturaWeb.etiquetaPago(f.getFormaPago(), f.getPlazoMeses()));
        }
        for (Factura f : viajes.getPasados()) {
            salidas.put(f.getNumero(), Formato.fechaHora(f.getSalida()));
            totales.put(f.getNumero(), Formato.precio(f.getTotal()));
            pagos.put(f.getNumero(), FacturaWeb.etiquetaPago(f.getFormaPago(), f.getPlazoMeses()));
        }
        req.setAttribute("viajes", viajes);
        req.setAttribute("salidasFacturas", salidas);
        req.setAttribute("totalesFacturas", totales);
        req.setAttribute("pagosFacturas", pagos);
        return true;
    }

    private boolean cargarFactura(HttpServletRequest req, HttpServletResponse resp,
                                  MisViajesControlador ctrl) throws IOException {
        Resultado<Factura> res = ctrl.factura(numero(req.getParameter("numero")));
        if (res.isSesionExpirada()) {
            AplicacionWeb.cerrarSesion(req.getSession());
            req.getSession().invalidate();
            ir(req, resp, "/login?vencida=1");
            return false;
        }
        if (!res.isExito() || res.getDatos() == null) {
            req.setAttribute("error", res.getMensaje());
            return true;
        }
        Factura factura = res.getDatos();
        Map<Long, String> qrs = FacturaWeb.qrsBase64(factura.getBoletos());
        Map<Long, String> embarques = new HashMap<>();
        Map<Long, String> salidas = new HashMap<>();
        Map<Long, String> llegadas = new HashMap<>();
        Map<Long, String> clases = new HashMap<>();
        Map<Long, String> asientos = new HashMap<>();
        Map<Long, String> tipos = new HashMap<>();
        for (Boleto b : factura.getBoletos()) {
            embarques.put(b.getId(), FacturaWeb.embarque(b.getSalida()));
            salidas.put(b.getId(), Formato.fechaHora(b.getSalida()));
            llegadas.put(b.getId(), Formato.fechaHora(b.getLlegada()));
            clases.put(b.getId(), FacturaWeb.etiquetaClase(b.getClase()));
            asientos.put(b.getId(), FacturaWeb.etiquetaAsiento(b));
            tipos.put(b.getId(), FacturaWeb.etiquetaTipo(b.getTipo()));
        }
        Map<Integer, String> basesLineas = new HashMap<>();
        Map<Integer, String> descuentosLineas = new HashMap<>();
        Map<Integer, String> recargosLineas = new HashMap<>();
        Map<Integer, String> subtotalesLineas = new HashMap<>();
        Map<Integer, String> clasesLineas = new HashMap<>();
        Map<Integer, String> tiposLineas = new HashMap<>();
        for (LineaFactura l : factura.getDetalle()) {
            basesLineas.put(l.getLinea(), Formato.precio(l.getTarifaBase()));
            descuentosLineas.put(l.getLinea(), Formato.precio(l.getDescuento()));
            recargosLineas.put(l.getLinea(), Formato.precio(l.getRecargo()));
            subtotalesLineas.put(l.getLinea(), Formato.precio(l.getSubtotal()));
            clasesLineas.put(l.getLinea(), FacturaWeb.etiquetaClase(l.getClase()));
            tiposLineas.put(l.getLinea(), FacturaWeb.etiquetaTipo(l.getTipo()));
        }

        if (factura.getValorCuota() != null && factura.getMonedaReferencia() != null
                && !"USD".equals(factura.getMonedaReferencia()) && factura.getTasa() != null) {
            BigDecimal eq = Reserva.equivalente(factura.getValorCuota(), factura.getTasa(), factura.getMonedaReferencia());
            req.setAttribute("cuotaEquivalenteTexto", Formato.importe(eq, factura.getMonedaReferencia()));
        }
        if (factura.getMonedaReferencia() != null && !"USD".equals(factura.getMonedaReferencia())) {
            req.setAttribute("totalReferenciaTexto",
                    Formato.importe(factura.getTotalReferencia(), factura.getMonedaReferencia()));
            req.setAttribute("tasaTexto", Formato.tasa(factura.getTasa()));
        }

        req.setAttribute("factura", factura);
        req.setAttribute("pnrEspaciado", FacturaWeb.pnrEspaciado(factura.getCodigoReserva()));
        req.setAttribute("fechaCompraTexto", Formato.fechaHora(factura.getFecha()));
        req.setAttribute("salidaTexto", Formato.fechaHora(factura.getSalida()));
        req.setAttribute("subtotalTexto", Formato.precio(factura.getSubtotal()));
        req.setAttribute("ivaTexto", Formato.precio(factura.getIva()));
        req.setAttribute("totalTexto", Formato.precio(factura.getTotal()));
        req.setAttribute("pagoTexto", FacturaWeb.etiquetaPago(factura.getFormaPago(), factura.getPlazoMeses()));
        req.setAttribute("valorCuotaTexto", Formato.precio(factura.getValorCuota()));
        req.setAttribute("qrsPorBoleto", qrs);
        req.setAttribute("embarquesPorBoleto", embarques);
        req.setAttribute("salidasPorBoleto", salidas);
        req.setAttribute("llegadasPorBoleto", llegadas);
        req.setAttribute("clasesPorBoleto", clases);
        req.setAttribute("asientosPorBoleto", asientos);
        req.setAttribute("tiposPorBoleto", tipos);
        req.setAttribute("basesLineas", basesLineas);
        req.setAttribute("descuentosLineas", descuentosLineas);
        req.setAttribute("recargosLineas", recargosLineas);
        req.setAttribute("subtotalesLineas", subtotalesLineas);
        req.setAttribute("clasesLineas", clasesLineas);
        req.setAttribute("tiposLineas", tiposLineas);
        if (!factura.getBoletos().isEmpty()) {
            Boleto principal = factura.getBoletos().get(0);
            req.setAttribute("codigoQrPrincipal", principal.getCodigoQr());
        }
        return true;
    }

    private long numero(String texto) {
        try {
            long numero = Long.parseLong(texto);
            if (numero > 0) {
                return numero;
            }
        } catch (NumberFormatException e) {
            throw new ErrorWeb("Número de factura no válido");
        }
        throw new ErrorWeb("Número de factura no válido");
    }
}
