package ec.edu.monster.controladores;

import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.utils.Formato;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// revisado y aprobado por Marcos Escobar
/** Apoyo sin servlets para mostrar facturas, pases de abordar y el historial de viajes por PNR. */
public final class FacturaWeb {

    private FacturaWeb() {
    }

    // revisado y aprobado por Marcos Escobar
    public static String embarque(LocalDateTime salida) {
        return salida == null ? Formato.SIN_DATO : Formato.hora(salida.minusMinutes(30));
    }

    // revisado y aprobado por Marcos Escobar
    public static String etiquetaClase(String clase) {
        if (clase == null || clase.isBlank()) {
            return Formato.SIN_DATO;
        }
        return switch (clase.trim().toUpperCase()) {
            case "PREFERENTE" -> "Preferente";
            case "ECONOMICA" -> "Económica";
            default -> clase;
        };
    }

    // revisado y aprobado por Marcos Escobar
    public static String etiquetaTipo(TipoPasajero tipo) {
        if (tipo == null) {
            return Formato.SIN_DATO;
        }
        return switch (tipo) {
            case ADULTO -> "Adulto";
            case NINO -> "Niño";
            case INFANTE -> "Infante";
        };
    }

    // revisado y aprobado por Marcos Escobar
    public static String etiquetaAsiento(Boleto boleto) {
        if (boleto == null) {
            return Formato.SIN_DATO;
        }
        if (boleto.esInfante()) {
            String acomp = boleto.getAcompanante();
            return acomp == null || acomp.isBlank() ? "En brazos" : "En brazos · " + acomp;
        }
        return boleto.getAsiento() == null || boleto.getAsiento().isBlank() ? Formato.SIN_DATO : boleto.getAsiento();
    }

    // revisado y aprobado por Marcos Escobar
    public static String etiquetaPago(String formaPago, int plazoMeses) {
        if ("CREDITO".equalsIgnoreCase(formaPago) && plazoMeses > 0) {
            return "Crédito " + plazoMeses + " m";
        }
        return "Contado";
    }

    // revisado y aprobado por Marcos Escobar
    public static String pnrEspaciado(String pnr) {
        if (pnr == null || pnr.isBlank()) {
            return Formato.SIN_DATO;
        }
        String limpio = pnr.trim().toUpperCase();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < limpio.length(); i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(limpio.charAt(i));
        }
        return sb.toString();
    }

    // revisado y aprobado por Marcos Escobar
    public static Map<Long, String> qrsBase64(List<Boleto> boletos) {
        Map<Long, String> map = new HashMap<>();
        if (boletos == null) {
            return map;
        }
        for (Boleto b : boletos) {
            if (b.getQrPng() != null && b.getQrPng().length > 0) {
                map.put(b.getId(), Base64.getEncoder().encodeToString(b.getQrPng()));
            }
        }
        return map;
    }
}
