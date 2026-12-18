package ec.edu.monster.servicios;

import java.security.SecureRandom;

public final class CodigoReservaService {
    // revisado y aprobado por Marcos Escobar
    // Sin I, O, 0 ni 1 para que el PNR no se confunda al dictarlo o leerlo.
    public static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom AZAR = new SecureRandom();

    private CodigoReservaService() {
    }

    // revisado y aprobado por Marcos Escobar
    public static String generar() {
        StringBuilder codigo = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            codigo.append(ALFABETO.charAt(AZAR.nextInt(ALFABETO.length())));
        }
        return codigo.toString();
    }

    // revisado y aprobado por Marcos Escobar
    public static String validar(String valor) {
        String codigo = valor == null ? "" : valor.strip().toUpperCase(java.util.Locale.ROOT);
        if (!codigo.matches("[" + ALFABETO + "]{6}")) {
            throw new ErrorNegocio("Código de reserva no válido");
        }
        return codigo;
    }
}
