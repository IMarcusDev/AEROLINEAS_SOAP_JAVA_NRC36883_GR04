package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.modelos.enums.TipoPasajero;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.util.Locale;
import java.util.regex.Pattern;

// revisado y aprobado por Marcos Escobar
/**
 * Validaciones locales con las mismas reglas del servidor de Cóndor, para avisar en línea antes de
 * enviar. El servidor vuelve a validar todo.
 */
public final class ValidadorDatos {

    public static final BigDecimal IMPORTE_MAXIMO = new BigDecimal("99999999.99");

    private static final Pattern CORREO = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    private static final Pattern USUARIO = Pattern.compile("[a-z0-9._-]{3,50}");
    private static final Pattern PASAPORTE = Pattern.compile("[A-Z0-9]{5,20}");
    private static final Pattern IMPORTE = Pattern.compile("\\d{1,8}([.,]\\d{1,2})?");

    private ValidadorDatos() { }

    /** Cédula ecuatoriana: 10 dígitos, provincia 01-24 o 30, tercer dígito menor que 6 y módulo 10. */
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

    /** Pasaporte de 5 a 20 letras o números, sin espacios ni guiones (se compara en mayúsculas). */
    public static boolean pasaporteValido(String pasaporte) {
        return pasaporte != null && PASAPORTE.matcher(pasaporte.trim().toUpperCase(Locale.ROOT)).matches();
    }

    /** ADULTO desde 12 años, NINO de 2 a 11 e INFANTE menor de 2, a la fecha del primer vuelo; null si no es válida. */
    public static TipoPasajero tipoPasajero(LocalDate nacimiento, LocalDate fechaViaje) {
        if (nacimiento == null || fechaViaje == null || nacimiento.isAfter(fechaViaje)) {
            return null;
        }
        int anios = Period.between(nacimiento, fechaViaje).getYears();
        if (anios >= 12) {
            return TipoPasajero.ADULTO;
        }
        return anios >= 2 ? TipoPasajero.NINO : TipoPasajero.INFANTE;
    }

    public static boolean correoValido(String correo) {
        return correo != null && correo.trim().length() <= 150
                && CORREO.matcher(correo.trim().toLowerCase(Locale.ROOT)).matches();
    }

    public static boolean usuarioValido(String usuario) {
        return usuario != null && USUARIO.matcher(usuario.trim().toLowerCase(Locale.ROOT)).matches();
    }

    public static boolean claveValida(String clave) {
        return clave != null && clave.length() >= 8 && clave.length() <= 128 && !clave.trim().isEmpty();
    }

    public static ValidacionResultado validarLogin(String usuario, String clave) {
        if (usuario == null || usuario.trim().isEmpty()) {
            return ValidacionResultado.error(Campo.USUARIO, "Ingrese el usuario");
        }
        if (clave == null || clave.isEmpty()) {
            return ValidacionResultado.error(Campo.CLAVE, "Ingrese la clave");
        }
        return ValidacionResultado.valido();
    }

    public static ValidacionResultado validarRegistro(String cedula, String nombres, String correo, String usuario,
                                                      String clave, String confirmacion) {
        if (!cedulaValida(cedula == null ? null : cedula.trim())) {
            return ValidacionResultado.error(Campo.CEDULA, "Cédula no válida");
        }
        if (nombres == null || nombres.trim().isEmpty() || nombres.trim().length() > 120) {
            return ValidacionResultado.error(Campo.NOMBRES, "Ingrese los nombres");
        }
        if (!correoValido(correo)) {
            return ValidacionResultado.error(Campo.CORREO, "Correo o usuario no válido");
        }
        if (!usuarioValido(usuario)) {
            return ValidacionResultado.error(Campo.USUARIO, "Correo o usuario no válido");
        }
        if (!claveValida(clave)) {
            return ValidacionResultado.error(Campo.CLAVE, "Ingrese una clave de 8 a 128 caracteres");
        }
        if (!clave.equals(confirmacion)) {
            return ValidacionResultado.error(Campo.CONFIRMACION, "Las claves no coinciden");
        }
        return ValidacionResultado.valido();
    }

    /** Importe en USD mayor que cero, con hasta dos decimales (coma o punto); null si no es válido. */
    public static BigDecimal importe(String texto) {
        String limpio = texto == null ? "" : texto.trim();
        if (!IMPORTE.matcher(limpio).matches()) {
            return null;
        }
        BigDecimal valor = new BigDecimal(limpio.replace(',', '.'));
        return valor.signum() > 0 && valor.compareTo(IMPORTE_MAXIMO) <= 0 ? valor : null;
    }
}
