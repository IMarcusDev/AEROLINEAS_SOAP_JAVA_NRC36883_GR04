package ec.edu.monster.controlador;

import ec.edu.monster.modelos.data.Asiento;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.Pasajero;
import ec.edu.monster.modelos.enums.TipoPasajero;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

// revisado y aprobado por Marcos Escobar
/**
 * Selección de asientos de un tramo con actualización optimista: cada toque cambia de inmediato el mapa
 * y, cuando todos los pasajeros con asiento tienen uno, la lista completa se envía al servidor. Si el
 * servidor la rechaza, se vuelve a la última asignación confirmada.
 */
public final class SeleccionAsientos {

    public static final String OCUPADO = "Asiento ocupado: ";
    public static final String NO_VALIDO = "Asiento no válido para este vuelo";
    public static final String EMERGENCIA = "Un niño o un adulto con infante no puede ir en la salida de emergencia";

    /** Qué pasó con un toque o una sugerencia. */
    public enum Tipo {
        /** El asiento no se puede tomar; se informa sin llamar al servidor. */
        RECHAZADO,
        /** No cambió nada (se tocó el asiento que el pasajero ya tenía). */
        SIN_CAMBIO,
        /** Cambió el mapa, pero aún faltan pasajeros sin asiento. */
        PARCIAL,
        /** Todos tienen asiento y hay cambios que enviar al servidor. */
        ENVIAR
    }

    /** Resultado de un toque: tipo, mensaje si se rechazó y asientos que cambiaron (para animarlos). */
    public static final class Cambio {
        private final Tipo tipo;
        private final String mensaje;
        private final Set<String> asientos;

        Cambio(Tipo tipo, String mensaje, Set<String> asientos) {
            this.tipo = tipo;
            this.mensaje = mensaje;
            this.asientos = Collections.unmodifiableSet(asientos);
        }

        public Tipo getTipo() {
            return tipo;
        }

        public String getMensaje() {
            return mensaje;
        }

        public Set<String> getAsientos() {
            return asientos;
        }
    }

    private final MapaAvion mapa;
    private final List<Pasajero> sentados;
    private final Set<Integer> restringidos = new HashSet<>();
    private Map<Integer, String> confirmadas;
    private Map<Integer, String> actuales;
    private int activo;

    /**
     * @param sentados  pasajeros que ocupan asiento, en orden
     * @param conInfante números de los adultos que llevan un infante
     * @param confirmadas asientos que el servidor ya retiene para este carrito en este vuelo
     */
    public SeleccionAsientos(MapaAvion mapa, List<Pasajero> sentados, Set<Integer> conInfante,
                             Map<Integer, String> confirmadas) {
        this.mapa = mapa;
        this.sentados = new ArrayList<>(sentados);
        for (Pasajero p : sentados) {
            if (p.getTipo() == TipoPasajero.NINO || conInfante.contains(p.getNumero())) {
                restringidos.add(p.getNumero());
            }
        }
        this.confirmadas = new TreeMap<>(confirmadas);
        this.actuales = new TreeMap<>(confirmadas);
        this.activo = primeroSinAsiento();
    }

    // revisado y aprobado por Marcos Escobar
    /** Al abrir el mapa elige el primer pasajero sin asiento; si todos tienen, el primero de la lista. */
    private int primeroSinAsiento() {
        for (Pasajero p : sentados) {
            if (actuales.get(p.getNumero()) == null) {
                return p.getNumero();
            }
        }
        return sentados.isEmpty() ? 0 : sentados.get(0).getNumero();
    }

    public MapaAvion getMapa() {
        return mapa;
    }

    public List<Pasajero> getSentados() {
        return Collections.unmodifiableList(sentados);
    }

    /** Asignación que se muestra en el mapa (incluye los cambios aún no confirmados). */
    public Map<Integer, String> actuales() {
        return Collections.unmodifiableMap(actuales);
    }

    public Map<Integer, String> confirmadas() {
        return Collections.unmodifiableMap(confirmadas);
    }

    public int getActivo() {
        return activo;
    }

    public void activar(int numero) {
        for (Pasajero p : sentados) {
            if (p.getNumero() == numero) {
                activo = numero;
                return;
            }
        }
    }

    public boolean completa() {
        for (Pasajero p : sentados) {
            if (actuales.get(p.getNumero()) == null) {
                return false;
            }
        }
        return !sentados.isEmpty();
    }

    public boolean pendiente() {
        return !actuales.equals(confirmadas);
    }

    /** Número del pasajero que tiene ese asiento en la selección actual, o null. */
    public Integer pasajeroEn(String codigo) {
        for (Map.Entry<Integer, String> a : actuales.entrySet()) {
            if (a.getValue().equals(codigo)) {
                return a.getKey();
            }
        }
        return null;
    }

    /**
     * Toque sobre un asiento con el pasajero activo: lo asigna, o intercambia si ese asiento es de otro
     * pasajero del mismo carrito. Después pasa al siguiente pasajero sin asiento.
     */
    public Cambio tocar(String codigo) {
        Asiento asiento = mapa.asiento(codigo);
        if (asiento == null) {
            return new Cambio(Tipo.RECHAZADO, NO_VALIDO, Collections.singleton(String.valueOf(codigo)));
        }
        Integer dueno = pasajeroEn(codigo);
        if (dueno == null && asiento.deOtro()) {
            return new Cambio(Tipo.RECHAZADO, OCUPADO + codigo, Collections.singleton(codigo));
        }
        if (dueno != null && dueno == activo) {
            return new Cambio(Tipo.SIN_CAMBIO, null, Collections.emptySet());
        }
        String anterior = actuales.get(activo);
        if (!permitido(activo, asiento) || dueno != null && !permitido(dueno, mapa.asiento(anterior))) {
            return new Cambio(Tipo.RECHAZADO, EMERGENCIA, Collections.singleton(codigo));
        }
        Set<String> cambiados = new LinkedHashSet<>();
        cambiados.add(codigo);
        if (anterior != null) {
            cambiados.add(anterior);
        }
        if (dueno != null) {
            if (anterior == null) {
                actuales.remove(dueno);
            } else {
                actuales.put(dueno, anterior);
            }
        }
        actuales.put(activo, codigo);
        activo = siguienteSinAsiento(activo);
        return new Cambio(completa() && pendiente() ? Tipo.ENVIAR : Tipo.PARCIAL, null, cambiados);
    }

    /** Aplica la sugerencia del servidor a todos los pasajeros. */
    public Cambio aplicar(Map<Integer, String> sugerencia) {
        Set<String> cambiados = new LinkedHashSet<>(actuales.values());
        actuales = new TreeMap<>(sugerencia);
        cambiados.addAll(actuales.values());
        activo = siguienteSinAsiento(activo);
        if (!pendiente()) {
            return new Cambio(Tipo.SIN_CAMBIO, null, Collections.emptySet());
        }
        return new Cambio(completa() ? Tipo.ENVIAR : Tipo.PARCIAL, null, cambiados);
    }

    /** El servidor aceptó: lo enviado pasa a ser la asignación confirmada. */
    public void confirmar(Map<Integer, String> delServidor) {
        confirmadas = new TreeMap<>(delServidor);
        actuales = new TreeMap<>(delServidor);
    }

    /** El servidor rechazó: vuelve a la última asignación confirmada y devuelve los asientos que cambian. */
    public Set<String> revertir() {
        Set<String> cambiados = new LinkedHashSet<>();
        Set<Integer> numeros = new HashSet<>(actuales.keySet());
        numeros.addAll(confirmadas.keySet());
        for (Integer numero : numeros) {
            String antes = actuales.get(numero);
            String despues = confirmadas.get(numero);
            if (!Objects.equals(antes, despues)) {
                if (antes != null) {
                    cambiados.add(antes);
                }
                if (despues != null) {
                    cambiados.add(despues);
                }
            }
        }
        actuales = new TreeMap<>(confirmadas);
        activo = primeroSinAsiento();
        return cambiados;
    }

    private boolean permitido(int pasajero, Asiento asiento) {
        return asiento == null || !asiento.isSalidaEmergencia() || !restringidos.contains(pasajero);
    }

    /** El primer pasajero sin asiento a partir del que sigue al indicado; si todos tienen, el mismo. */
    private int siguienteSinAsiento(int desde) {
        int inicio = 0;
        for (int i = 0; i < sentados.size(); i++) {
            if (sentados.get(i).getNumero() == desde) {
                inicio = i;
                break;
            }
        }
        for (int k = 1; k <= sentados.size(); k++) {
            Pasajero p = sentados.get((inicio + k) % sentados.size());
            if (actuales.get(p.getNumero()) == null) {
                return p.getNumero();
            }
        }
        return desde;
    }
}
