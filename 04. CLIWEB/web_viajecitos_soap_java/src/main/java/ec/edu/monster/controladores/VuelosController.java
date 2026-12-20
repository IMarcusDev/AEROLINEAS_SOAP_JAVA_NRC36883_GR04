package ec.edu.monster.controladores;

import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResultadoBusqueda;
import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.modelos.servicios.CondorSoap;
import ec.edu.monster.modelos.servicios.ErrorWeb;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.web.AplicacionWeb;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.xml.ws.WebServiceException;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/vuelos")
public class VuelosController extends WebController {

    // revisado y aprobado por Marcos Escobar: conserva catálogo sin filtros y suma búsqueda ida/regreso y pasajeros
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        AplicacionWeb app = AplicacionWeb.de(req.getSession());
        BusquedaControlador busqueda = app.crearBusquedaControlador();
        // revisado y aprobado por Marcos Escobar
        if (req.getParameter("vencida") != null) {
            req.setAttribute("error", CarritoControlador.RESERVA_VENCIDA);
        }
        try {
            Resultado<List<Ciudad>> ciudades = busqueda.ciudades();
            if (!ciudades.isExito()) {
                req.setAttribute("error", ciudades.getMensaje());
                vista(req, resp, "vuelos");
                return;
            }
            req.setAttribute("ciudades", ciudades.getDatos());
            Map<String, String> nombres = new HashMap<>();
            ciudades.getDatos().forEach(ciudad -> nombres.put(ciudad.getCodigo(), ciudad.getNombre()));
            req.setAttribute("nombresCiudades", nombres);

            if (req.getParameter("buscar") != null) {
                buscar(req, app, busqueda);
            } else {
                cargarCatalogo(req);
            }
        } catch (ErrorWeb | WebServiceException e) {
            if (!mostrarError(req, resp, e)) {
                return;
            }
        }
        vista(req, resp, "vuelos");
    }

    private void cargarCatalogo(HttpServletRequest req) {
        var resultado = CondorSoap.vuelos().listarCatalogoVuelos(req.getParameter("origen"),
                req.getParameter("destino"), req.getParameter("fecha"));
        CondorSoap.verificar(resultado.getEstado(), resultado.getMensaje());
        req.setAttribute("vuelos", resultado.getVuelos());
    }

    // revisado y aprobado por Marcos Escobar: búsqueda de solo ida o ida y regreso con fechas sugeridas
    private void buscar(HttpServletRequest req, AplicacionWeb app, BusquedaControlador busqueda) {
        String tipo = BusquedaWeb.esIdaYRegreso(req.getParameter("tipo"))
                ? BusquedaWeb.TIPO_IDA_VUELTA : BusquedaWeb.TIPO_IDA;
        SolicitudBusqueda solicitud = BusquedaWeb.leerSolicitud(
                tipo,
                req.getParameter("origen"),
                req.getParameter("destino"),
                req.getParameter("fecha"),
                req.getParameter("regreso"),
                req.getParameter("adultos"),
                req.getParameter("ninos"),
                req.getParameter("infantes"));
        req.setAttribute("tipo", tipo);
        req.setAttribute("solicitud", solicitud);
        req.setAttribute("adultos", solicitud.getPasajeros().getAdultos());
        req.setAttribute("ninos", solicitud.getPasajeros().getNinos());
        req.setAttribute("infantes", solicitud.getPasajeros().getInfantes());

        String errorRegreso = BusquedaWeb.validarTipoYRegreso(tipo, solicitud.getRegreso());
        if (errorRegreso != null) {
            req.setAttribute("error", errorRegreso);
            return;
        }
        ValidacionResultado validacion = busqueda.validar(solicitud);
        if (!validacion.isValido()) {
            req.setAttribute("error", validacion.getMensaje());
            return;
        }

        app.getViaje().nuevaBusqueda(solicitud);
        req.setAttribute("busquedaValida", true);

        Resultado<ResultadoBusqueda> resIda = busqueda.buscarTramo(
                solicitud.getOrigen(), solicitud.getDestino(), solicitud.getIda());
        if (!resIda.isExito()) {
            req.setAttribute("error", resIda.getMensaje());
            return;
        }
        prepararTramo(req, "Ida", resIda.getDatos(), solicitud.getPasajeros());

        if (solicitud.idaYRegreso()) {
            Resultado<ResultadoBusqueda> resRegreso = busqueda.buscarTramo(
                    solicitud.getDestino(), solicitud.getOrigen(), solicitud.getRegreso());
            if (!resRegreso.isExito()) {
                req.setAttribute("error", resRegreso.getMensaje());
                return;
            }
            prepararTramo(req, "Regreso", resRegreso.getDatos(), solicitud.getPasajeros());
        }
    }

    // revisado y aprobado por Marcos Escobar: prepara motivos de no elegibilidad y textos formateados
    private void prepararTramo(HttpServletRequest req, String sufijo, ResultadoBusqueda resultado,
                               ConteoPasajeros pasajeros) {
        req.setAttribute("resultado" + sufijo, resultado);
        Map<Integer, String> motivos = new HashMap<>();
        Map<Integer, String> salidas = new HashMap<>();
        Map<Integer, String> llegadas = new HashMap<>();
        Map<Integer, String> precios = new HashMap<>();
        List<Vuelo> todos = new ArrayList<>();
        if (resultado.getMayorValor() != null) {
            todos.add(resultado.getMayorValor());
        }
        todos.addAll(resultado.getOtros());
        for (Vuelo v : todos) {
            String motivo = BusquedaWeb.motivoNoElegible(v, pasajeros);
            if (motivo != null) {
                motivos.put(v.getId(), motivo);
            }
            salidas.put(v.getId(), Formato.fechaHora(v.getSalida()));
            llegadas.put(v.getId(), Formato.fechaHora(v.getLlegada()));
            precios.put(v.getId(), Formato.precio(v.getValor()));
        }
        Map<String, String> etiquetasFechas = new HashMap<>();
        for (LocalDate f : resultado.getFechasConVuelos()) {
            etiquetasFechas.put(f.toString(), Formato.fechaCorta(f));
        }
        req.setAttribute("motivos" + sufijo, motivos);
        req.setAttribute("salidas" + sufijo, salidas);
        req.setAttribute("llegadas" + sufijo, llegadas);
        req.setAttribute("precios" + sufijo, precios);
        req.setAttribute("etiquetasFechas" + sufijo, etiquetasFechas);
    }
}
