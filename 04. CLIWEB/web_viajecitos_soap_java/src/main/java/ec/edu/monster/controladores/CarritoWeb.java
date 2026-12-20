package ec.edu.monster.controladores;

import ec.edu.monster.modelos.data.Asiento;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.FormularioPasajero;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.Pasajero;
import ec.edu.monster.modelos.enums.TipoDocumento;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

// revisado y aprobado por Marcos Escobar
/** Apoyo sin servlets para el flujo web del carrito: pasajeros, mapa de cabina, retención y navegación. */
public final class CarritoWeb {

    public static final long SEGUNDOS_EXTENDER = 180;

    private CarritoWeb() {
    }

    // revisado y aprobado por Marcos Escobar
    /** Fila de la cabina dividida en izquierda y derecha del pasillo, con banderas de ala, salida y preferente. */
    public static final class FilaMapa {
        private final int numero;
        private final boolean preferente;
        private final boolean emergencia;
        private final boolean ala;
        private final List<Asiento> izquierda;
        private final List<Asiento> derecha;

        public FilaMapa(int numero, boolean preferente, boolean emergencia, boolean ala,
                        List<Asiento> izquierda, List<Asiento> derecha) {
            this.numero = numero;
            this.preferente = preferente;
            this.emergencia = emergencia;
            this.ala = ala;
            this.izquierda = Collections.unmodifiableList(izquierda);
            this.derecha = Collections.unmodifiableList(derecha);
        }

        public int getNumero() {
            return numero;
        }

        public boolean isPreferente() {
            return preferente;
        }

        public boolean isEmergencia() {
            return emergencia;
        }

        public boolean isAla() {
            return ala;
        }

        public List<Asiento> getIzquierda() {
            return izquierda;
        }

        public List<Asiento> getDerecha() {
            return derecha;
        }
    }

    // revisado y aprobado por Marcos Escobar
    public static List<FormularioPasajero> leerPasajeros(int cantidad, Function<String, String> param) {
        int total = Math.max(1, Math.min(cantidad, 9));
        List<FormularioPasajero> lista = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            String flagTitular = param.apply("titular_" + i);
            boolean titular = "1".equals(flagTitular) || "on".equalsIgnoreCase(flagTitular)
                    || "true".equalsIgnoreCase(flagTitular);
            LocalDate nacimiento = BusquedaWeb.leerFecha(param.apply("nacimiento_" + i));
            String acompStr = param.apply("acompanante_" + i);
            Integer acompanante = null;
            if (acompStr != null && !acompStr.isBlank()) {
                int val = BusquedaWeb.leerEntero(acompStr, -1);
                if (val > 0) {
                    acompanante = val;
                }
            }
            if (titular) {
                lista.add(FormularioPasajero.titular(nacimiento));
            } else {
                String nombres = limpiar(param.apply("nombres_" + i));
                String tipoDocStr = limpiar(param.apply("tipoDoc_" + i));
                TipoDocumento tipoDoc = "PASAPORTE".equalsIgnoreCase(tipoDocStr)
                        ? TipoDocumento.PASAPORTE : TipoDocumento.CEDULA;
                String documento = limpiar(param.apply("documento_" + i));
                if (tipoDoc == TipoDocumento.PASAPORTE) {
                    documento = documento.toUpperCase(Locale.ROOT);
                }
                lista.add(new FormularioPasajero(nombres, tipoDoc, documento, nacimiento, acompanante, false));
            }
        }
        return lista;
    }

    // revisado y aprobado por Marcos Escobar
    public static Map<Integer, String> leerAsignaciones(Carrito carrito, Function<String, String> param) {
        Map<Integer, String> asignaciones = new TreeMap<>();
        if (carrito == null) {
            return asignaciones;
        }
        for (Pasajero pasajero : carrito.pasajerosConAsiento()) {
            String asiento = limpiar(param.apply("asiento_" + pasajero.getNumero()));
            if (!asiento.isEmpty()) {
                asignaciones.put(pasajero.getNumero(), asiento.toUpperCase(Locale.ROOT));
            }
        }
        return asignaciones;
    }

    // revisado y aprobado por Marcos Escobar
    public static List<FilaMapa> construirFilas(MapaAvion mapa) {
        if (mapa == null) {
            return List.of();
        }
        Map<Integer, List<Asiento>> porFila = new TreeMap<>();
        for (Asiento asiento : mapa.getAsientos()) {
            porFila.computeIfAbsent(asiento.getFila(), k -> new ArrayList<>()).add(asiento);
        }
        int colIzq = mapa.columnasIzquierda();
        List<FilaMapa> filas = new ArrayList<>();
        for (Map.Entry<Integer, List<Asiento>> entry : porFila.entrySet()) {
            int num = entry.getKey();
            List<Asiento> izq = new ArrayList<>();
            List<Asiento> der = new ArrayList<>();
            for (Asiento asiento : entry.getValue()) {
                int col = mapa.columna(asiento.getLetra());
                if (col >= 0 && col < colIzq) {
                    izq.add(asiento);
                } else {
                    der.add(asiento);
                }
            }
            boolean preferente = num <= mapa.getFilasPreferentes();
            boolean emergencia = mapa.getFilasEmergencia().contains(num);
            boolean ala = num >= mapa.getFilaAlaInicio() && num <= mapa.getFilaAlaFin();
            filas.add(new FilaMapa(num, preferente, emergencia, ala, izq, der));
        }
        return filas;
    }

    // revisado y aprobado por Marcos Escobar
    public static boolean puedeExtender(Carrito carrito, long segundosRestantes) {
        return carrito != null && carrito.retieneAsientos() && !carrito.isExtendido()
                && segundosRestantes > 0 && segundosRestantes <= SEGUNDOS_EXTENDER;
    }

    // revisado y aprobado por Marcos Escobar
    public static String destinoRetomar(Carrito carrito) {
        if (carrito == null) {
            return "/vuelos";
        }
        if (carrito.getPasajeros().isEmpty()) {
            return "/carrito?paso=pasajeros";
        }
        if (carrito.isListoParaPagar()) {
            return "/carrito?paso=pago";
        }
        return "/carrito?paso=asientos";
    }

    // revisado y aprobado por Marcos Escobar
    public static String destinoCarrito(String idaStr, String regresoStr) {
        int ida = BusquedaWeb.leerEntero(idaStr, -1);
        if (ida <= 0) {
            return null;
        }
        if (regresoStr != null && !regresoStr.isBlank()) {
            int regreso = BusquedaWeb.leerEntero(regresoStr, -1);
            if (regreso > 0) {
                return "/carrito?ida=" + ida + "&regreso=" + regreso;
            }
        }
        return "/carrito?ida=" + ida;
    }

    private static String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}
