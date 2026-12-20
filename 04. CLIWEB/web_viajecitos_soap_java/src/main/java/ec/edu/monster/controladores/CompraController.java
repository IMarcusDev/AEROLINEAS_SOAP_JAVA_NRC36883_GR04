package ec.edu.monster.controladores;

import ec.edu.monster.config.WsConfig;
import ec.edu.monster.modelos.data.Busqueda;
import ec.edu.monster.modelos.data.Reserva;
import ec.edu.monster.modelos.servicios.CondorSoap;
import ec.edu.monster.modelos.servicios.ErrorWeb;
// revisado y aprobado por Marcos Escobar: proxies del paquete único ec.edu.monster.ws
import ec.edu.monster.ws.VueloDTO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.xml.ws.WebServiceException;
import java.io.IOException;
import java.math.BigDecimal;

@WebServlet("/compra")
public class CompraController extends WebController {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        mostrarReserva(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("confirmar".equals(req.getParameter("accion"))) {
            confirmar(req, resp);
            return;
        }
        try {
            VueloDTO vuelo = buscarVuelo(req);
            var asientos = CondorSoap.vuelos().listarAsientos(vuelo.getIdVuelo());
            CondorSoap.verificar(asientos.getEstado(), asientos.getMensaje());
            String asiento = req.getParameter("asiento");
            if (asientos.getAsientos().stream().noneMatch(a -> a.getCodigo().equals(asiento) && !a.isOcupado())) {
                throw new ErrorWeb("Seleccione un asiento disponible");
            }

            String pago = req.getParameter("pago");
            int plazo = Reserva.validarPago(pago, req.getParameter("plazo"), WsConfig.plazoMinimo(), WsConfig.plazoMaximo());
            var monedas = CondorSoap.conversion().listarMonedas();
            CondorSoap.verificar(monedas.getEstado(), monedas.getMensaje());
            String moneda = Reserva.validarMoneda(req.getParameter("moneda"), monedas.getMonedas());
            var reserva = new Reserva(vuelo.getIdVuelo(), vuelo.getCiudadOrigen(), vuelo.getCiudadDestino(),
                    asiento, pago, plazo, moneda);

            BigDecimal iva = Reserva.calcularIva(vuelo.getValor(), WsConfig.iva());
            BigDecimal total = vuelo.getValor().add(iva);
            req.setAttribute("iva", iva);
            req.setAttribute("total", total);
            req.setAttribute("vuelo", vuelo);
            if (plazo > 0) {
                var simulacion = CondorSoap.credito().simularAmortizacion(total, plazo);
                CondorSoap.verificar(simulacion.getEstado(), simulacion.getMensaje());
                req.setAttribute("cuotas", simulacion.getCuotas());
                req.setAttribute("valorCuota", simulacion.getValorCuota());
            }
            if (!"USD".equals(moneda)) {
                var conversion = CondorSoap.conversion().convertirMonto(token(req), total, moneda);
                CondorSoap.verificar(conversion.getEstado(), conversion.getMensaje());
                req.setAttribute("equivalente", conversion.getConvertido());
                if (plazo > 0) {
                    BigDecimal valorCuota = (BigDecimal) req.getAttribute("valorCuota");
                    req.setAttribute("cuotaEquivalente", Reserva.equivalente(valorCuota, conversion.getTasa(), moneda));
                }
            }

            req.getSession().setAttribute("reserva", reserva);
            req.setAttribute("reservaActual", reserva);
            vista(req, resp, "confirmar");
        } catch (ErrorWeb | WebServiceException e) {
            if (mostrarError(req, resp, e)) {
                mostrarReserva(req, resp);
            }
        }
    }

    private void confirmar(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Reserva reserva = (Reserva) req.getSession().getAttribute("reserva");
        if (reserva == null || !reserva.getClave().equals(req.getParameter("reserva"))) {
            req.setAttribute("error", "La reserva venció. Seleccione el vuelo otra vez.");
            vista(req, resp, "reserva");
            return;
        }

        try {
            long numero;
            synchronized (reserva) {
                if (reserva.getFactura() == null) {
                    var compra = CondorSoap.compra().comprarBoleto(token(req), reserva.getIdVuelo(), reserva.getAsiento(),
                            reserva.getPago(), reserva.getPlazo(), reserva.getMoneda(), reserva.getClave());
                    CondorSoap.verificar(compra.getEstado(), compra.getMensaje());
                    reserva.setFactura(compra.getFactura().getNumeroFactura());
                }
                numero = reserva.getFactura();
            }
            ir(req, resp, "/factura?numero=" + numero);
        } catch (ErrorWeb | WebServiceException e) {
            if (mostrarError(req, resp, e)) {
                req.setAttribute("reservaActual", reserva);
                vista(req, resp, "confirmar");
            }
        }
    }

    private void mostrarReserva(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            VueloDTO vuelo = buscarVuelo(req);
            var asientos = CondorSoap.vuelos().listarAsientos(vuelo.getIdVuelo());
            CondorSoap.verificar(asientos.getEstado(), asientos.getMensaje());
            var monedas = CondorSoap.conversion().listarMonedas();
            CondorSoap.verificar(monedas.getEstado(), monedas.getMensaje());
            req.setAttribute("vuelo", vuelo);
            req.setAttribute("asientos", asientos.getAsientos());
            req.setAttribute("hayAsientos", asientos.getAsientos().stream().anyMatch(a -> !a.isOcupado()));
            req.setAttribute("monedas", monedas.getMonedas());
            req.setAttribute("plazoMinimo", WsConfig.plazoMinimo());
            req.setAttribute("plazoMaximo", WsConfig.plazoMaximo());
        } catch (ErrorWeb | WebServiceException e) {
            if (!mostrarError(req, resp, e)) {
                return;
            }
        }
        vista(req, resp, "reserva");
    }

    private VueloDTO buscarVuelo(HttpServletRequest req) {
        int id = entero(req.getParameter("vuelo"), "Vuelo");
        String origen = req.getParameter("origen");
        String destino = req.getParameter("destino");
        Busqueda.validarRuta(origen, destino);
        var resultado = CondorSoap.vuelos().buscarVuelos(origen, destino);
        CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
        return resultado.getVuelos().stream().filter(v -> v.getIdVuelo() == id).findFirst()
                .orElseThrow(() -> new ErrorWeb("Vuelo no Disponible"));
    }
}
