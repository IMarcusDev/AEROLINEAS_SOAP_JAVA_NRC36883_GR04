package ec.edu.monster.servicios;

import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.UUID;

public final class Validaciones {
    public static final ZoneId ZONA = ZoneId.of("America/Guayaquil");

    private Validaciones() {
    }

    public static String texto(String valor, int maximo, String campo) {
        if (valor == null || valor.isBlank() || valor.strip().length() > maximo) {
            throw new ErrorNegocio(campo + " no válido");
        }
        return valor.strip();
    }

    public static String codigo(String valor) {
        String codigo = texto(valor, 3, "Código de ciudad").toUpperCase(Locale.ROOT);
        if (!codigo.matches("[A-Z]{3}")) {
            throw new ErrorNegocio("Código de ciudad no válido");
        }
        return codigo;
    }

    // revisado y aprobado por Marcos Escobar
    // Una fecha vacía responde lo mismo que una mal escrita (ECUD3).
    public static LocalDate fechaViaje(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new ErrorNegocio("Ingrese la fecha en formato AAAA-MM-DD");
        }
        try {
            LocalDate fecha = LocalDate.parse(valor.strip());
            if (fecha.isBefore(LocalDate.now(ZONA))) {
                throw new ErrorNegocio("La fecha de viaje no puede ser pasada");
            }
            return fecha;
        } catch (DateTimeParseException e) {
            throw new ErrorNegocio("Ingrese la fecha en formato AAAA-MM-DD");
        }
    }

    public static boolean cedulaValida(String cedula) {
        if (cedula == null || !cedula.matches("[0-9]{10}")) {
            return false;
        }

        int provincia = Integer.parseInt(cedula.substring(0, 2));
        if ((provincia < 1 || provincia > 24) && provincia != 30 || cedula.charAt(2) >= '6') {
            return false;
        }

        int suma = 0;
        for (int i = 0; i < 9; i++) {
            int digito = cedula.charAt(i) - '0';
            if (i % 2 == 0) {
                digito *= 2;
            }
            suma += digito > 9 ? digito - 9 : digito;
        }

        return (10 - suma % 10) % 10 == cedula.charAt(9) - '0';
    }

    // revisado y aprobado por Marcos Escobar
    // Pasaporte: de 5 a 20 letras o números, sin espacios ni guiones; se guarda en mayúsculas.
    public static String pasaporte(String valor) {
        String pasaporte = valor == null ? "" : valor.strip().toUpperCase(Locale.ROOT);
        if (!pasaporte.matches("[A-Z0-9]{5,20}")) {
            throw new ErrorNegocio("Pasaporte no válido");
        }
        return pasaporte;
    }

    // revisado y aprobado por Marcos Escobar
    // Fecha de nacimiento en formato AAAA-MM-DD, no futura y de hace menos de 120 años.
    public static LocalDate fechaNacimiento(String valor, LocalDate hoy) {
        try {
            LocalDate fecha = LocalDate.parse(valor == null ? "" : valor.strip());
            if (fecha.isAfter(hoy) || fecha.isBefore(hoy.minusYears(120))) {
                throw new ErrorNegocio("Fecha de nacimiento no válida");
            }
            return fecha;
        } catch (DateTimeParseException e) {
            throw new ErrorNegocio("Fecha de nacimiento no válida");
        }
    }

    // revisado y aprobado por Marcos Escobar
    // Tipo de pasajero según la edad a la fecha del primer tramo: ADULTO desde 12 años,
    // NINO de 2 a 11 e INFANTE menor de 2.
    public static String tipoPasajero(LocalDate nacimiento, LocalDate fechaViaje) {
        if (nacimiento.isAfter(fechaViaje)) {
            throw new ErrorNegocio("Fecha de nacimiento no válida");
        }
        int anios = Period.between(nacimiento, fechaViaje).getYears();
        if (anios >= 12) {
            return "ADULTO";
        }
        return anios >= 2 ? "NINO" : "INFANTE";
    }

    // revisado y aprobado por Marcos Escobar
    public static String idCarrito(String valor) {
        try {
            String id = valor == null ? "" : valor.strip().toLowerCase(Locale.ROOT);
            if (!UUID.fromString(id).toString().equals(id)) {
                throw new IllegalArgumentException();
            }
            return id;
        } catch (IllegalArgumentException e) {
            throw new ErrorNegocio("Carrito no disponible");
        }
    }

    // revisado y aprobado por Marcos Escobar
    public static String claveIdempotencia(String clave) {
        if (clave == null || !clave.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new ErrorNegocio("Clave no válida");
        }
        return clave;
    }
}
