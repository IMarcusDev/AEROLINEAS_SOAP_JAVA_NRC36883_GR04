package ec.edu.monster.modelos.data;

import ec.edu.monster.modelos.servicios.ErrorWeb;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

public record Busqueda(String origen, String destino, String fecha) {
    private static final ZoneId ECUADOR = ZoneId.of("America/Guayaquil");

    public static LocalDate hoy() {
        return LocalDate.now(ECUADOR);
    }

    public static void validarRuta(String origen, String destino) {
        if (origen == null || destino == null || !origen.matches("[A-Z]{3}") || !destino.matches("[A-Z]{3}")) {
            throw new ErrorWeb("Seleccione las ciudades de origen y destino");
        }
        if (origen.equals(destino)) {
            throw new ErrorWeb("La ciudad de origen y destino deben ser distintas");
        }
    }

    public void validar() {
        validarRuta(origen, destino);
        if (fecha == null || fecha.length() != 10) {
            throw new ErrorWeb("Ingrese una fecha de viaje válida");
        }
        try {
            if (LocalDate.parse(fecha).isBefore(hoy())) {
                throw new ErrorWeb("La fecha de viaje no puede ser pasada");
            }
        } catch (DateTimeParseException e) {
            throw new ErrorWeb("Ingrese una fecha de viaje válida");
        }
    }
}
