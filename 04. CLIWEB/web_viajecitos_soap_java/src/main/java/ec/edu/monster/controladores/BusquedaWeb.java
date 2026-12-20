package ec.edu.monster.controladores;

import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.data.Vuelo;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/** Apoyo sin servlets para leer y validar los parámetros del buscador web (ida, ida y regreso y pasajeros). */
public final class BusquedaWeb {

    public static final String TIPO_IDA = "IDA";
    public static final String TIPO_IDA_VUELTA = "IDA_VUELTA";

    private BusquedaWeb() {
    }

    // revisado y aprobado por Marcos Escobar
    public static SolicitudBusqueda leerSolicitud(String tipo, String origen, String destino, String fechaIda,
                                                  String fechaRegreso, String adultos, String ninos, String infantes) {
        String origenLimpio = codigo(origen);
        String destinoLimpio = codigo(destino);
        LocalDate ida = leerFecha(fechaIda);
        boolean idaYRegreso = esIdaYRegreso(tipo);
        LocalDate regreso = idaYRegreso ? leerFecha(fechaRegreso) : null;
        ConteoPasajeros conteo = new ConteoPasajeros(
                leerEntero(adultos, 1),
                leerEntero(ninos, 0),
                leerEntero(infantes, 0));
        return new SolicitudBusqueda(origenLimpio, destinoLimpio, ida, regreso, conteo);
    }

    // revisado y aprobado por Marcos Escobar
    public static boolean esIdaYRegreso(String tipo) {
        return TIPO_IDA_VUELTA.equalsIgnoreCase(tipo == null ? "" : tipo.trim());
    }

    // revisado y aprobado por Marcos Escobar
    public static String validarTipoYRegreso(String tipo, LocalDate regreso) {
        if (esIdaYRegreso(tipo) && regreso == null) {
            return "Ingrese una fecha de regreso válida";
        }
        return null;
    }

    // revisado y aprobado por Marcos Escobar
    public static LocalDate leerFecha(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(valor.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // revisado y aprobado por Marcos Escobar
    public static int leerEntero(String valor, int defecto) {
        if (valor == null || valor.isBlank()) {
            return defecto;
        }
        try {
            return Integer.parseInt(valor.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // revisado y aprobado por Marcos Escobar
    public static String motivoNoElegible(Vuelo vuelo, ConteoPasajeros pasajeros) {
        return BusquedaControlador.motivoNoElegible(vuelo, pasajeros);
    }

    private static String codigo(String valor) {
        return valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
    }
}
