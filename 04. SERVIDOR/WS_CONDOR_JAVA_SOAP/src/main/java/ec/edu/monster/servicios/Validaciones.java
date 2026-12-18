package ec.edu.monster.servicios;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Locale;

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

    public static LocalDate fechaViaje(String valor) {
        try {
            LocalDate fecha = LocalDate.parse(texto(valor, 10, "Fecha de viaje"));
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
}
