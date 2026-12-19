package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.SeleccionAsientos;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.MapaAvion;
import ec.edu.monster.modelos.data.Pasajero;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Sugerencia;
import ec.edu.monster.modelos.data.Tramo;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.MapaAsientosTexto;
import ec.edu.monster.vista.utils.Tabla;
import ec.edu.monster.vista.utils.Terminal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

// revisado y aprobado por Marcos Escobar
/**
 * Seleccionar Asiento y Retener Asientos. El mapa se dibuja en texto; el código de un asiento lo asigna al
 * pasajero activo y, cuando todos tienen asiento en el vuelo, la lista completa se envía al servidor, que
 * inicia la retención. Si el servidor rechaza un asiento, la selección vuelve a la última confirmada.
 */
public class AsientosView extends Pantalla {

    static final String FALTAN_ASIENTOS = "Asigne un asiento a cada pasajero";
    static final String RESERVA_EXTENDIDA = "Se extendió su reserva 10 minutos";
    /** «Extender» aparece en los últimos tres minutos, como en el móvil. */
    private static final long SEGUNDOS_EXTENDER = 180;

    private final CarritoControlador carrito;
    private final Map<Integer, SeleccionAsientos> selecciones = new HashMap<>();
    private List<Pasajero> sentados;
    private Set<Integer> conInfante;
    private List<Tramo> tramos;
    private int indice;
    private String aviso;

    public AsientosView(AplicacionTerminal app, Terminal t) {
        super(app, t);
        this.carrito = app.crearCarritoControlador();
    }

    // revisado y aprobado por Marcos Escobar
    CompraFlujo.Paso mostrar() {
        Carrito actual = carrito.actual();
        if (actual == null) {
            t.error(CarritoControlador.SIN_CARRITO);
            return CompraFlujo.Paso.MENU;
        }
        sentados = actual.pasajerosConAsiento();
        conInfante = new HashSet<>(actual.adultosConInfante());
        tramos = actual.getTramos();
        while (true) {
            if (reservaVencida(carrito)) {
                return CompraFlujo.Paso.MENU;
            }
            Vuelo vuelo = tramos.get(indice).getVuelo();
            SeleccionAsientos seleccion = selecciones.get(vuelo.getId());
            if (seleccion == null) {
                CompraFlujo.Paso paso = cargarMapa(vuelo.getId());
                if (paso != null) {
                    return paso;
                }
                continue;
            }
            pintar(vuelo, seleccion);
            String entrada = t.pedir("\nAsiento u opción").toUpperCase(Locale.ROOT).replace(" ", "");
            CompraFlujo.Paso paso = atender(entrada, vuelo.getId(), seleccion);
            if (paso != null) {
                return paso;
            }
        }
    }

    // ------------------------------------------------------------------ mapa

    /** Pide el mapa del vuelo y conserva lo ya confirmado si se había cargado antes; un paso si hay que salir. */
    private CompraFlujo.Paso cargarMapa(int idVuelo) {
        t.procesando();
        Resultado<MapaAvion> r = carrito.mapa(idVuelo);
        if (!r.isExito()) {
            if (fallo(r)) {
                return CompraFlujo.Paso.MENU;
            }
            t.continuar();
            return CompraFlujo.Paso.ATRAS;
        }
        SeleccionAsientos anterior = selecciones.get(idVuelo);
        Map<Integer, String> confirmadas = anterior != null ? anterior.confirmadas() : delCarrito(idVuelo);
        SeleccionAsientos seleccion = new SeleccionAsientos(r.getDatos(), sentados, conInfante, confirmadas);
        if (anterior != null) {
            seleccion.activar(anterior.getActivo());
        }
        selecciones.put(idVuelo, seleccion);
        return null;
    }

    private Map<Integer, String> delCarrito(int idVuelo) {
        Carrito actual = carrito.actual();
        Tramo tramo = actual == null ? null : actual.tramo(idVuelo);
        return tramo == null ? new HashMap<>() : tramo.getAsignaciones();
    }

    // revisado y aprobado por Marcos Escobar
    private void pintar(Vuelo vuelo, SeleccionAsientos seleccion) {
        t.titulo("ASIENTOS", estadoReserva(carrito));
        t.linea((tramos.size() > 1 ? Estilo.negrita("Vuelo " + (indice + 1) + " de " + tramos.size()) + " · " : "")
                + vuelo.getNumero() + " · " + ciudad(vuelo.getOrigen()) + " → " + ciudad(vuelo.getDestino())
                + Estilo.gris(" · " + Formato.fechaCorta(vuelo.getSalida().toLocalDate()) + " "
                + Formato.hora(vuelo.getSalida())));
        t.vacia();
        t.linea(MapaAsientosTexto.dibujar(seleccion.getMapa(), seleccion.actuales(), seleccion.confirmadas(),
                seleccion.getActivo()));
        t.linea(Estilo.gris(MapaAsientosTexto.LEYENDA));
        t.vacia();
        Tabla tabla = new Tabla(" ", "N.º", "Pasajero", "Tipo", "Asiento", "Estado").derecha(1);
        for (Pasajero p : sentados) {
            String asiento = seleccion.actuales().get(p.getNumero());
            boolean confirmado = asiento != null && Objects.equals(asiento, seleccion.confirmadas().get(p.getNumero()));
            tabla.fila(p.getNumero() == seleccion.getActivo() ? "▶" : "", String.valueOf(p.getNumero()),
                    p.getNombres() + (conInfante.contains(p.getNumero()) ? Estilo.gris(" (con infante)") : ""),
                    p.getTipo().getEtiqueta(), asiento == null ? Formato.SIN_DATO : asiento,
                    asiento == null ? Estilo.gris("Sin asiento") : confirmado ? Estilo.verde("Retenido")
                            : Estilo.amarillo("Por enviar"));
        }
        t.linea(tabla.toString());
        if (aviso != null) {
            t.aviso(aviso);
        }
        if (seleccion.completa() && !seleccion.pendiente()) {
            t.exito("Todos tienen asiento en este vuelo");
        } else {
            Pasajero activo = pasajero(seleccion.getActivo());
            t.linea("Escriba el asiento para " + Estilo.negrita(activo == null ? "" : activo.getNombres())
                    + Estilo.gris(" (por ejemplo 7A)"));
        }
        StringBuilder opciones = new StringBuilder(Estilo.gris("Opciones: "))
                .append("P<n> cambiar de pasajero · S sugerir asientos juntos · SP sugerir con preferente");
        if (tramos.size() > 1) {
            opciones.append(" · V<n> ver otro vuelo");
        }
        if (puedeExtender()) {
            opciones.append(" · ").append(Estilo.amarillo("E extender la reserva"));
        }
        opciones.append(" · A actualizar · C ir al pago · 0 volver");
        t.linea(opciones.toString());
    }

    // ------------------------------------------------------------------ acciones

    // revisado y aprobado por Marcos Escobar
    private CompraFlujo.Paso atender(String entrada, int idVuelo, SeleccionAsientos seleccion) {
        if ("0".equals(entrada)) {
            return CompraFlujo.Paso.ATRAS;
        }
        if ("C".equals(entrada)) {
            return irAlPago();
        }
        if ("S".equals(entrada) || "SP".equals(entrada)) {
            return sugerir(idVuelo, seleccion, "SP".equals(entrada));
        }
        if ("E".equals(entrada) && puedeExtender()) {
            return extender();
        }
        if ("A".equals(entrada)) {
            return cargarMapa(idVuelo);
        }
        if (entrada.matches("P\\d")) {
            int numero = entrada.charAt(1) - '0';
            if (pasajero(numero) == null) {
                t.error(Terminal.OPCION_INVALIDA);
            } else {
                seleccion.activar(numero);
            }
            return null;
        }
        if (entrada.matches("V\\d") && tramos.size() > 1) {
            int n = entrada.charAt(1) - '0';
            if (n < 1 || n > tramos.size()) {
                t.error(Terminal.OPCION_INVALIDA);
            } else {
                indice = n - 1;
                aviso = null;
            }
            return null;
        }
        if (entrada.matches("\\d{1,2}[A-Z]")) {
            return tocar(idVuelo, seleccion, entrada);
        }
        t.error(Terminal.OPCION_INVALIDA);
        return null;
    }

    private CompraFlujo.Paso tocar(int idVuelo, SeleccionAsientos seleccion, String codigo) {
        SeleccionAsientos.Cambio cambio = seleccion.tocar(codigo);
        switch (cambio.getTipo()) {
            case RECHAZADO:
                t.error(cambio.getMensaje());
                return null;
            case ENVIAR:
                return enviar(idVuelo, seleccion);
            default:
                return null;
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** Envía la asignación completa del vuelo; si el servidor la rechaza, revierte y recarga el mapa real. */
    private CompraFlujo.Paso enviar(int idVuelo, SeleccionAsientos seleccion) {
        Map<Integer, String> enviadas = new HashMap<>(seleccion.actuales());
        t.procesando();
        Resultado<Carrito> r = carrito.asignar(idVuelo, enviadas);
        if (!r.isExito()) {
            if (r.isSesionExpirada() || CarritoControlador.RESERVA_VENCIDA.equals(r.getMensaje())
                    || CarritoControlador.SIN_CARRITO.equals(r.getMensaje())) {
                fallo(r);
                return CompraFlujo.Paso.MENU;
            }
            seleccion.revertir();
            t.error(r.getMensaje());
            return cargarMapa(idVuelo);
        }
        Tramo tramo = r.getDatos().tramo(idVuelo);
        seleccion.confirmar(tramo == null ? enviadas : tramo.getAsignaciones());
        List<String> codigos = new ArrayList<>();
        for (Pasajero p : sentados) {
            String c = seleccion.confirmadas().get(p.getNumero());
            if (c != null) {
                codigos.add(c);
            }
        }
        t.exito("Asientos retenidos: " + String.join(", ", codigos));
        return null;
    }

    private CompraFlujo.Paso sugerir(int idVuelo, SeleccionAsientos seleccion, boolean preferente) {
        t.procesando();
        Resultado<Sugerencia> r = carrito.sugerir(idVuelo, preferente);
        if (!r.isExito()) {
            return fallo(r) ? CompraFlujo.Paso.MENU : null;
        }
        Sugerencia sugerencia = r.getDatos();
        aviso = sugerencia.getAviso() == null || sugerencia.getAviso().isEmpty() ? null : sugerencia.getAviso();
        SeleccionAsientos.Cambio cambio = seleccion.aplicar(sugerencia.getAsignaciones());
        if (cambio.getTipo() == SeleccionAsientos.Tipo.ENVIAR) {
            return enviar(idVuelo, seleccion);
        }
        return null;
    }

    private CompraFlujo.Paso extender() {
        t.procesando();
        Resultado<Carrito> r = carrito.extender();
        if (!r.isExito()) {
            return fallo(r) ? CompraFlujo.Paso.MENU : null;
        }
        t.exito(RESERVA_EXTENDIDA);
        return null;
    }

    private boolean puedeExtender() {
        Carrito actual = carrito.actual();
        long restantes = carrito.segundosRestantes();
        return actual != null && !actual.isExtendido() && restantes > 0 && restantes <= SEGUNDOS_EXTENDER;
    }

    /** Solo se pasa al pago si el servidor ya retiene un asiento para cada pasajero en cada vuelo. */
    private CompraFlujo.Paso irAlPago() {
        Carrito actual = carrito.actual();
        if (actual == null) {
            t.error(CarritoControlador.RESERVA_VENCIDA);
            return CompraFlujo.Paso.MENU;
        }
        for (int i = 0; i < actual.getTramos().size(); i++) {
            if (actual.getTramos().get(i).getAsignaciones().size() < sentados.size()) {
                indice = i;
                t.error(FALTAN_ASIENTOS);
                return null;
            }
        }
        return CompraFlujo.Paso.SIGUIENTE;
    }

    private Pasajero pasajero(int numero) {
        for (Pasajero p : sentados) {
            if (p.getNumero() == numero) {
                return p;
            }
        }
        return null;
    }
}
