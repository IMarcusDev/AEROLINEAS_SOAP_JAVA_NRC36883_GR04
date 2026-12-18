package ec.edu.monster.modelos.repositorios;

import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.modelos.interfaces.VerificadorRed;
import ec.edu.monster.modelos.interfaces.VueloRepositorio;
import ec.edu.monster.modelos.soap.SoapTransporte;
import ec.edu.monster.modelos.soap.SoapLectorRespuesta;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

// revisado y aprobado por Marcos Escobar
/** VueloWebService: búsqueda por fecha, vuelo de mayor valor y catálogo. */
public class VueloSoapRepositorio extends RepositorioSoap implements VueloRepositorio {

    public VueloSoapRepositorio(String urlBase, SoapTransporte transporte, VerificadorRed red) {
        super(urlBase, SoapConfig.SERVICIO_VUELO, transporte, red);
    }

    @Override
    public Resultado<List<Vuelo>> buscarPorFecha(String origen, String destino, LocalDate fecha) {
        return invocar(peticion("buscarVuelosPorFecha")
                        .parametro("origen", origen)
                        .parametro("destino", destino)
                        .parametro("fecha", fecha == null ? "" : fecha.toString()),
                "Vuelo no Disponible", VueloSoapRepositorio::vuelos);
    }

    @Override
    public Resultado<Vuelo> mayorValor(String origen, String destino, LocalDate fecha) {
        return invocar(peticion("obtenerVueloMayorValor")
                        .parametro("origen", origen)
                        .parametro("destino", destino)
                        .parametro("fecha", fecha == null ? "" : fecha.toString()),
                "Vuelo no Disponible", r -> {
                    Map<String, String> vuelo = r.hijo("vuelo");
                    return vuelo == null ? null : vuelo(vuelo::get);
                });
    }

    @Override
    public Resultado<List<Vuelo>> catalogo(String origen, String destino, LocalDate fecha) {
        return invocar(peticion("listarCatalogoVuelos")
                        .parametro("origen", origen == null ? "" : origen)
                        .parametro("destino", destino == null ? "" : destino)
                        .parametro("fecha", fecha == null ? "" : fecha.toString()),
                "No se pudo consultar el catálogo de vuelos", VueloSoapRepositorio::vuelos);
    }

    private static List<Vuelo> vuelos(SoapLectorRespuesta respuesta) {
        return desdeElementos(respuesta, "vuelos", VueloSoapRepositorio::vuelo);
    }

    static Vuelo vuelo(Function<String, String> campo) {
        return new Vuelo(
                entero(campo.apply("idVuelo"), 0),
                textoOVacio(campo.apply("numeroVuelo")),
                textoOVacio(campo.apply("ciudadOrigen")),
                textoOVacio(campo.apply("ciudadDestino")),
                fechaHora(campo.apply("horaSalida")),
                fechaHora(campo.apply("horaLlegada")),
                decimal(campo.apply("valor")),
                entero(campo.apply("capacidad"), 0),
                campo.apply("situacion"),
                textoOVacio(campo.apply("modeloAvion")),
                entero(campo.apply("asientosLibres"), 0),
                entero(campo.apply("duracionMinutos"), 0));
    }

    static LocalDateTime fechaHora(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(texto.trim().replace(' ', 'T'));
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
