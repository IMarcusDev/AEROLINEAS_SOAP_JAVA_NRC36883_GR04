package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResultadoBusqueda;
import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.modelos.interfaces.CiudadRepositorio;
import ec.edu.monster.modelos.interfaces.VueloRepositorio;
import ec.edu.monster.servicios.CatalogoServicio;
import ec.edu.monster.utils.Formato;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

// revisado y aprobado por Marcos Escobar
/**
 * Buscador de vuelos. Cada tramo usa dos operaciones de Cóndor: buscarVuelosPorFecha para la lista y
 * obtenerVueloMayorValor para el vuelo que se destaca arriba. Si no hay vuelos ese día, el catálogo de
 * la misma ruta da las fechas que sí tienen vuelos.
 */
public class BusquedaControlador {

    public static final ZoneId ZONA = ZoneId.of("America/Guayaquil");
    public static final String VUELO_NO_DISPONIBLE = "Vuelo no Disponible";
    public static final String SIN_ASIENTOS = "No hay asientos suficientes en este vuelo";

    private final VueloRepositorio vuelos;
    private final CiudadRepositorio ciudades;
    private final CatalogoServicio catalogo;
    private final Clock reloj;

    public BusquedaControlador(VueloRepositorio vuelos, CiudadRepositorio ciudades, CatalogoServicio catalogo,
                               Clock reloj) {
        this.vuelos = vuelos;
        this.ciudades = ciudades;
        this.catalogo = catalogo;
        this.reloj = reloj;
    }

    public LocalDate hoy() {
        return LocalDate.now(reloj.withZone(ZONA));
    }

    /** Ciudades con aeropuerto; la primera respuesta se guarda para las demás pantallas. */
    public Resultado<List<Ciudad>> ciudades() {
        List<Ciudad> guardadas = catalogo.getCiudades();
        if (guardadas != null && !guardadas.isEmpty()) {
            return Resultado.ok(guardadas, "");
        }
        Resultado<List<Ciudad>> resultado = ciudades.ciudades();
        if (resultado.isExito()) {
            catalogo.guardarCiudades(resultado.getDatos());
        }
        return resultado;
    }

    /** Consulta el catálogo sin restringir la ruta ni la fecha y conserva las salidas con cupo. */
    public Resultado<List<Vuelo>> vuelosDisponibles() {
        Resultado<List<Vuelo>> respuesta = vuelos.catalogo(null, null, null);
        if (!respuesta.isExito()) {
            return respuesta;
        }
        LocalDateTime ahora = LocalDateTime.now(reloj.withZone(ZONA));
        List<Vuelo> disponibles = new ArrayList<>();
        for (Vuelo vuelo : respuesta.getDatos()) {
            if (vuelo.disponible() && vuelo.getSalida() != null && vuelo.getSalida().isAfter(ahora)) {
                disponibles.add(vuelo);
            }
        }
        return Resultado.ok(disponibles, respuesta.getMensaje());
    }

    /** Cada término puede coincidir con el vuelo, cualquiera de sus ciudades o la fecha de salida. */
    public List<Vuelo> filtrarVuelos(List<Vuelo> disponibles, String texto) {
        String consulta = RutasLogica.normalizar(texto);
        if (consulta.isEmpty()) {
            return disponibles;
        }
        String[] terminos = consulta.split("\\s+");
        List<Vuelo> resultado = new ArrayList<>();
        for (Vuelo vuelo : disponibles) {
            LocalDate fecha = vuelo.getSalida().toLocalDate();
            String datos = RutasLogica.normalizar(vuelo.getNumero() + " " + vuelo.getOrigen() + " "
                    + vuelo.getDestino() + " " + nombreCiudad(vuelo.getOrigen()) + " "
                    + nombreCiudad(vuelo.getDestino()) + " " + fecha + " "
                    + Formato.fechaHora(vuelo.getSalida()) + " " + Formato.fechaLarga(fecha));
            boolean coincide = true;
            for (String termino : terminos) {
                if (!datos.contains(termino)) {
                    coincide = false;
                    break;
                }
            }
            if (coincide) {
                resultado.add(vuelo);
            }
        }
        return resultado;
    }

    public String nombreCiudad(String codigo) {
        Ciudad ciudad = catalogo.ciudad(codigo);
        return ciudad == null ? codigo : ciudad.getNombre();
    }

    /** Ciudades cuyo código, nombre o provincia contienen el texto, sin distinguir tildes. */
    public static List<Ciudad> filtrar(List<Ciudad> lista, String texto) {
        String buscado = RutasLogica.normalizar(texto);
        List<Ciudad> resultado = new ArrayList<>();
        for (Ciudad c : lista) {
            if (buscado.isEmpty() || RutasLogica.normalizar(c.getCodigo()).contains(buscado)
                    || RutasLogica.normalizar(c.getNombre()).contains(buscado)
                    || RutasLogica.normalizar(c.getProvincia()).contains(buscado)) {
                resultado.add(c);
            }
        }
        return resultado;
    }

    /** Validaciones del ECUD en el orden en que se muestran. */
    public ValidacionResultado validar(SolicitudBusqueda solicitud) {
        if (vacio(solicitud.getOrigen())) {
            return ValidacionResultado.error(Campo.ORIGEN, "Seleccione las ciudades de origen y destino");
        }
        if (vacio(solicitud.getDestino())) {
            return ValidacionResultado.error(Campo.DESTINO, "Seleccione las ciudades de origen y destino");
        }
        if (solicitud.getOrigen().equalsIgnoreCase(solicitud.getDestino())) {
            return ValidacionResultado.error(Campo.DESTINO, "La ciudad de origen y destino deben ser distintas");
        }
        if (solicitud.getIda() == null) {
            return ValidacionResultado.error(Campo.FECHA, "Ingrese una fecha de viaje válida");
        }
        if (solicitud.getIda().isBefore(hoy())) {
            return ValidacionResultado.error(Campo.FECHA, "La fecha de viaje no puede ser pasada");
        }
        if (solicitud.getRegreso() != null && solicitud.getRegreso().isBefore(solicitud.getIda())) {
            return ValidacionResultado.error(Campo.REGRESO, "Los vuelos deben estar en orden de fecha");
        }
        ConteoPasajeros pasajeros = solicitud.getPasajeros();
        String errorPasajeros = pasajeros == null ? "Debe viajar al menos un adulto" : pasajeros.error();
        if (errorPasajeros != null) {
            return ValidacionResultado.error(Campo.PASAJEROS, errorPasajeros);
        }
        return ValidacionResultado.valido();
    }

    /**
     * Busca un tramo. El vuelo de mayor valor viene de obtenerVueloMayorValor; los demás quedan en el orden
     * del servidor (valor de mayor a menor), incluidos los agotados, que se muestran sin poder elegirse.
     */
    public Resultado<ResultadoBusqueda> buscarTramo(String origen, String destino, LocalDate fecha) {
        Resultado<List<Vuelo>> lista = vuelos.buscarPorFecha(origen, destino, fecha);
        if (!lista.isExito()) {
            if (VUELO_NO_DISPONIBLE.equals(lista.getMensaje())) {
                return Resultado.ok(new ResultadoBusqueda(null, new ArrayList<>(),
                        fechasConVuelos(origen, destino)), VUELO_NO_DISPONIBLE);
            }
            return Resultado.error(lista.getMensaje());
        }

        Resultado<Vuelo> mayor = vuelos.mayorValor(origen, destino, fecha);
        if (!mayor.isExito() && !VUELO_NO_DISPONIBLE.equals(mayor.getMensaje())) {
            return Resultado.error(mayor.getMensaje());
        }
        Vuelo destacado = mayor.isExito() ? mayor.getDatos() : null;

        List<Vuelo> otros = new ArrayList<>();
        for (Vuelo v : lista.getDatos()) {
            if (destacado == null || v.getId() != destacado.getId()) {
                otros.add(v);
            }
        }
        return Resultado.ok(new ResultadoBusqueda(destacado, otros, new ArrayList<>()), lista.getMensaje());
    }

    /** Fechas futuras con al menos un vuelo disponible en la ruta, para sugerirlas en el estado vacío. */
    private List<LocalDate> fechasConVuelos(String origen, String destino) {
        Resultado<List<Vuelo>> catalogoRuta = vuelos.catalogo(origen, destino, null);
        TreeSet<LocalDate> fechas = new TreeSet<>();
        if (catalogoRuta.isExito()) {
            LocalDate hoy = hoy();
            for (Vuelo v : catalogoRuta.getDatos()) {
                if (v.getSalida() != null && v.disponible() && !v.getSalida().toLocalDate().isBefore(hoy)) {
                    fechas.add(v.getSalida().toLocalDate());
                }
            }
        }
        return new ArrayList<>(fechas);
    }

    /** Motivo por el que no se puede elegir el vuelo para esos pasajeros, o null si se puede. */
    public static String motivoNoElegible(Vuelo vuelo, ConteoPasajeros pasajeros) {
        if (vuelo.agotado()) {
            return VUELO_NO_DISPONIBLE;
        }
        if (pasajeros != null && vuelo.getAsientosLibres() < pasajeros.conAsiento()) {
            return SIN_ASIENTOS;
        }
        return null;
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.trim().isEmpty();
    }
}
