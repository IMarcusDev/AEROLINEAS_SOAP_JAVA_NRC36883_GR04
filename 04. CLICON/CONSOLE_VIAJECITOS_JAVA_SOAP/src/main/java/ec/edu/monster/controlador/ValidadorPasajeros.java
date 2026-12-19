package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.ErrorPasajero;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.enums.Campo;
import ec.edu.monster.modelos.enums.TipoDocumento;
import ec.edu.monster.modelos.enums.TipoPasajero;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// revisado y aprobado por Marcos Escobar
/**
 * Validación en el teléfono de los pasajeros del carrito, con las mismas reglas y mensajes que
 * registrarPasajeros en el servidor (sección 5.1). Evita una llamada por cada error de escritura.
 */
public final class ValidadorPasajeros {

    public static final String SIN_NOMBRES = "Ingrese los nombres del pasajero";
    public static final String CEDULA = "Cédula no válida";
    public static final String PASAPORTE = "Pasaporte no válido";
    public static final String NACIMIENTO = "Fecha de nacimiento no válida";
    public static final String REPETIDO = "El documento ya está en el carrito";
    public static final String SIN_ADULTO = "Debe viajar al menos un adulto";
    public static final String INFANTE = "Cada infante debe viajar con un adulto distinto";
    public static final String MAXIMO = "El carrito admite hasta 9 pasajeros";
    public static final String DOS_TITULARES = "Solo un pasajero puede ser el titular";

    private ValidadorPasajeros() { }

    /**
     * Tipo del pasajero a la fecha del primer vuelo. El titular sin fecha cuenta como adulto, porque el
     * cliente registrado es mayor de edad y el servidor completa su fecha.
     */
    public static TipoPasajero tipo(FormularioPasajero pasajero, LocalDate primerVuelo) {
        if (pasajero.esTitular() && pasajero.getFechaNacimiento() == null) {
            return TipoPasajero.ADULTO;
        }
        return ValidadorDatos.tipoPasajero(pasajero.getFechaNacimiento(), primerVuelo);
    }

    /** Devuelve el primer error o null si la lista se puede enviar. */
    public static ErrorPasajero validar(List<FormularioPasajero> pasajeros, LocalDate primerVuelo, LocalDate hoy) {
        if (pasajeros.size() > ConteoPasajeros.MAXIMO) {
            return new ErrorPasajero(-1, Campo.PASAJEROS, MAXIMO);
        }
        Set<String> documentos = new HashSet<>();
        boolean hayTitular = false;
        boolean hayAdulto = false;
        for (int i = 0; i < pasajeros.size(); i++) {
            FormularioPasajero p = pasajeros.get(i);
            if (p.esTitular()) {
                if (hayTitular) {
                    return new ErrorPasajero(i, Campo.NINGUNO, DOS_TITULARES);
                }
                hayTitular = true;
            } else {
                if (p.getNombres() == null || p.getNombres().trim().isEmpty()) {
                    return new ErrorPasajero(i, Campo.NOMBRES, SIN_NOMBRES);
                }
                String documento = p.getNumeroDocumento() == null ? "" : p.getNumeroDocumento().trim();
                if (p.getTipoDocumento() == TipoDocumento.PASAPORTE) {
                    if (!ValidadorDatos.pasaporteValido(documento)) {
                        return new ErrorPasajero(i, Campo.DOCUMENTO, PASAPORTE);
                    }
                } else if (!ValidadorDatos.cedulaValida(documento)) {
                    return new ErrorPasajero(i, Campo.DOCUMENTO, CEDULA);
                }
                if (!documentos.add(documento.toUpperCase(Locale.ROOT))) {
                    return new ErrorPasajero(i, Campo.DOCUMENTO, REPETIDO);
                }
                if (p.getFechaNacimiento() == null) {
                    return new ErrorPasajero(i, Campo.NACIMIENTO, NACIMIENTO);
                }
            }
            LocalDate nacimiento = p.getFechaNacimiento();
            if (nacimiento != null && (nacimiento.isAfter(hoy) || nacimiento.isBefore(hoy.minusYears(120)))) {
                return new ErrorPasajero(i, Campo.NACIMIENTO, NACIMIENTO);
            }
            hayAdulto |= tipo(p, primerVuelo) == TipoPasajero.ADULTO;
        }
        if (!hayAdulto) {
            return new ErrorPasajero(-1, Campo.PASAJEROS, SIN_ADULTO);
        }
        Set<Integer> adultosConInfante = new HashSet<>();
        for (int i = 0; i < pasajeros.size(); i++) {
            FormularioPasajero p = pasajeros.get(i);
            if (tipo(p, primerVuelo) != TipoPasajero.INFANTE) {
                continue;
            }
            Integer adulto = p.getAcompanante();
            boolean valido = adulto != null && adulto >= 1 && adulto <= pasajeros.size()
                    && tipo(pasajeros.get(adulto - 1), primerVuelo) == TipoPasajero.ADULTO;
            if (!valido || !adultosConInfante.add(adulto)) {
                return new ErrorPasajero(i, Campo.ACOMPANANTE, INFANTE);
            }
        }
        return null;
    }
}
