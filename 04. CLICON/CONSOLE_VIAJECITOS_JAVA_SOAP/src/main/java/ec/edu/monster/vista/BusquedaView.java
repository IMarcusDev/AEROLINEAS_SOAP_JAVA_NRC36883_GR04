package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResultadoBusqueda;
import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.utils.Arte;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Recuadro;
import ec.edu.monster.vista.utils.Tabla;
import ec.edu.monster.vista.utils.Terminal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * ECUD de búsqueda: solo ida o ida y regreso, ciudades, fechas y pasajeros con las validaciones del móvil. Cada
 * tramo muestra el vuelo de mayor valor en un recuadro doble y los demás vuelos del día en una tabla; si no hay
 * vuelos, «Vuelo no Disponible» con las fechas que sí tienen vuelos en la ruta.
 */
public class BusquedaView extends Pantalla {

    private final BusquedaControlador busqueda;

    public BusquedaView(AplicacionTerminal app, Terminal t) {
        super(app, t);
        this.busqueda = app.crearBusquedaControlador();
    }

    // revisado y aprobado por Marcos Escobar
    public void mostrar() {
        mostrar(null);
    }

    void mostrar(Vuelo sugerido) {
        List<Ciudad> lista = ciudades();
        if (lista == null) {
            return;
        }
        Vuelo alternativa = sugerido;
        do {
            SolicitudBusqueda solicitud = formulario(lista, alternativa);
            alternativa = solicitud == null ? null : buscar(solicitud);
        } while (alternativa != null);
    }

    /** Devuelve la alternativa del catálogo cuando el usuario decide buscar otra ruta o fecha. */
    private Vuelo buscar(SolicitudBusqueda solicitud) {
        app.getViaje().nuevaBusqueda(solicitud);
        Seleccion ida = elegirVuelo(1, solicitud, solicitud.getOrigen(), solicitud.getDestino(), solicitud.getIda());
        if (ida == null || ida.alternativa() != null) {
            return ida == null ? null : ida.alternativa();
        }
        app.getViaje().elegirIda(ida.vuelo());
        List<Vuelo> vuelos = new ArrayList<>();
        vuelos.add(ida.vuelo());
        if (solicitud.idaYRegreso()) {
            Seleccion regreso = elegirVuelo(2, solicitud, solicitud.getDestino(), solicitud.getOrigen(),
                    solicitud.getRegreso());
            if (regreso == null || regreso.alternativa() != null) {
                return regreso == null ? null : regreso.alternativa();
            }
            app.getViaje().elegirRegreso(regreso.vuelo());
            vuelos.add(regreso.vuelo());
        }
        if (!confirmarSeleccion(vuelos, solicitud.getPasajeros())) {
            return null;
        }
        if (!exigirSesion("Inicie sesión para continuar con la compra")) {
            return null;
        }
        CarritoControlador carrito = app.crearCarritoControlador();
        t.procesando();
        Resultado<Carrito> r = carrito.iniciar(vuelos);
        if (!r.isExito()) {
            fallo(r);
            return null;
        }
        new CompraFlujo(app, t).ejecutar(CompraFlujo.PASAJEROS);
        return null;
    }

    // ------------------------------------------------------------------ formulario

    // revisado y aprobado por Marcos Escobar
    /** Pide los datos hasta que pasan la validación del ECUD; devuelve null si el usuario vuelve. */
    private SolicitudBusqueda formulario(List<Ciudad> lista, Vuelo sugerido) {
        while (true) {
            t.titulo("BUSCAR VUELOS", estadoReserva(app.crearCarritoControlador()));
            t.linea("1. Solo ida");
            t.linea("2. Ida y regreso");
            t.linea("0. Volver");
            String opcion = t.pedir("\nSeleccione una opción");
            if ("0".equals(opcion)) {
                return null;
            }
            if (!"1".equals(opcion) && !"2".equals(opcion)) {
                t.error(Terminal.OPCION_INVALIDA);
                continue;
            }
            boolean idaYRegreso = "2".equals(opcion);
            t.vacia();
            t.linea("Ciudades con vuelos:");
            listarCiudades(lista);
            Ciudad origen = elegirCiudad("Origen", lista, sugerido == null ? "UIO" : sugerido.getOrigen());
            if (origen == null) {
                return null;
            }
            Ciudad destino = elegirCiudad("Destino", lista, sugerido == null ? null : sugerido.getDestino());
            if (destino == null) {
                return null;
            }
            LocalDate manana = busqueda.hoy().plusDays(1);
            LocalDate ida = t.pedirFecha("Fecha de ida", sugerido == null ? manana : sugerido.getSalida().toLocalDate());
            if (ida == null) {
                return null;
            }
            LocalDate regreso = null;
            if (idaYRegreso) {
                regreso = t.pedirFecha("Fecha de regreso", null);
                if (regreso == null) {
                    return null;
                }
            }
            t.linea(Estilo.gris("Hasta 9 pasajeros. Cada infante viaja con un adulto distinto."));
            int adultos = t.pedirEntero("Adultos (12 años o más)", 0, 9, 1);
            int ninos = t.pedirEntero("Niños (de 2 a 11 años)", 0, 9, 0);
            int infantes = t.pedirEntero("Infantes (menores de 2 años, en brazos)", 0, 9, 0);
            SolicitudBusqueda solicitud = new SolicitudBusqueda(origen.getCodigo(), destino.getCodigo(), ida, regreso,
                    new ConteoPasajeros(adultos, ninos, infantes));
            ValidacionResultado validacion = busqueda.validar(solicitud);
            if (validacion.isValido()) {
                return solicitud;
            }
            t.error(validacion.getMensaje());
        }
    }

    // ------------------------------------------------------------------ resultados

    // revisado y aprobado por Marcos Escobar
    /** Resultados de un tramo: elegir un vuelo, probar otra fecha o abrir el catálogo. */
    private Seleccion elegirVuelo(int paso, SolicitudBusqueda solicitud, String origen, String destino, LocalDate fecha) {
        LocalDate dia = fecha;
        while (true) {
            String titulo = paso == 1 ? "VUELO DE IDA" : "VUELO DE REGRESO";
            t.titulo(titulo, solicitud.idaYRegreso() ? Estilo.gris("Paso " + paso + " de 2") : "");
            t.linea(ciudad(origen) + "  →  " + ciudad(destino) + Estilo.gris("  ·  " + Formato.fechaCorta(dia)
                    + "  ·  " + pasajeros(solicitud.getPasajeros())));
            t.procesando();
            Resultado<ResultadoBusqueda> r = busqueda.buscarTramo(origen, destino, dia);
            if (!r.isExito()) {
                fallo(r);
                return null;
            }
            ResultadoBusqueda resultado = r.getDatos();
            boolean sinVuelos = resultado.sinVuelos();
            List<LocalDate> fechas = resultado.getFechasConVuelos();
            List<Vuelo> opciones = List.of();
            if (sinVuelos) {
                mostrarSinVuelos(origen, destino, dia, fechas);
            } else {
                opciones = mostrarVuelos(resultado, solicitud.getPasajeros());
            }
            int explorar = (sinVuelos ? fechas.size() : opciones.size()) + 1;
            t.linea("  " + explorar + ". Ver todos los vuelos");
            while (true) {
                int n = t.pedirEntero("\nSeleccione una opción (0 = volver)", 0, explorar, null);
                if (n == 0) {
                    return null;
                }
                if (n == explorar) {
                    Vuelo alternativa = new CatalogoVuelosView(app, t).elegir();
                    if (alternativa != null) {
                        return new Seleccion(null, alternativa);
                    }
                    break;
                }
                if (sinVuelos) {
                    dia = fechas.get(n - 1);
                    break;
                }
                Vuelo vuelo = opciones.get(n - 1);
                String motivo = BusquedaControlador.motivoNoElegible(vuelo, solicitud.getPasajeros());
                if (motivo == null) {
                    return new Seleccion(vuelo, null);
                }
                t.error(motivo);
            }
        }
    }

    private record Seleccion(Vuelo vuelo, Vuelo alternativa) { }

    /** «Vuelo no Disponible» con las fechas sugeridas. */
    private void mostrarSinVuelos(String origen, String destino, LocalDate dia, List<LocalDate> fechas) {
        t.vacia();
        t.linea(Recuadro.de(Recuadro.Marco.SIMPLE, Estilo.amarillo(BusquedaControlador.VUELO_NO_DISPONIBLE),
                "No hay vuelos de " + origen + " a " + destino + " el " + Formato.fechaCorta(dia) + "."));
        t.error(BusquedaControlador.VUELO_NO_DISPONIBLE);
        if (fechas.isEmpty()) {
            t.linea(Arte.vacio("Por ahora no hay otras fechas con vuelos en esta ruta."));
            return;
        }
        t.vacia();
        t.linea("Fechas con vuelos en esta ruta:");
        for (int i = 0; i < fechas.size(); i++) {
            t.linea("  " + (i + 1) + ". " + Formato.fechaCorta(fechas.get(i)) + Estilo.gris("  ("
                    + Terminal.fecha(fechas.get(i)) + ")"));
        }
    }

    // revisado y aprobado por Marcos Escobar
    /** Dibuja el vuelo de mayor valor y la tabla de los demás; devuelve la lista numerada en pantalla. */
    private List<Vuelo> mostrarVuelos(ResultadoBusqueda resultado, ConteoPasajeros pasajeros) {
        List<Vuelo> opciones = new ArrayList<>();
        Vuelo mayor = resultado.getMayorValor();
        t.vacia();
        if (mayor != null) {
            opciones.add(mayor);
            t.linea(Recuadro.de(Recuadro.Marco.DOBLE, Estilo.amarillo("★ VUELO DE MAYOR VALOR"), 60, List.of(
                    Estilo.negrita("1.  " + mayor.getNumero()) + "   " + mayor.getOrigen() + " " + Formato.hora(mayor.getSalida())
                            + "  ──✈──  " + mayor.getDestino() + " " + Formato.hora(mayor.getLlegada()),
                    Estilo.gris("Directo · " + Formato.duracion(mayor.getDuracionMinutos()) + " · "
                            + mayor.getModeloAvion() + " · " + libres(mayor)),
                    Estilo.negrita(Formato.precio(mayor.getValor())) + Estilo.gris(" por persona")
                            + estado(mayor, pasajeros))));
        } else {
            t.aviso(BusquedaControlador.VUELO_NO_DISPONIBLE + ": todos los vuelos del día están agotados.");
        }
        if (!resultado.getOtros().isEmpty()) {
            t.vacia();
            t.linea(Estilo.negrita("Otros vuelos del día"));
            Tabla tabla = new Tabla("N.º", "Vuelo", "Salida", "Llegada", "Duración", "Avión", "Libres", "Precio",
                    "Estado").derecha(0, 6, 7);
            for (Vuelo v : resultado.getOtros()) {
                opciones.add(v);
                String motivo = BusquedaControlador.motivoNoElegible(v, pasajeros);
                tabla.fila(String.valueOf(opciones.size()), v.getNumero(), Formato.hora(v.getSalida()),
                        Formato.hora(v.getLlegada()), Formato.duracion(v.getDuracionMinutos()), v.getModeloAvion(),
                        String.valueOf(v.getAsientosLibres()), Formato.precio(v.getValor()),
                        motivo == null ? Estilo.verde("Disponible")
                                : v.agotado() ? Estilo.gris("Agotado") : Estilo.amarillo(motivo));
            }
            t.linea(tabla.toString());
        }
        return opciones;
    }

    /** Resumen de la selección antes de pedir la sesión: vuelos y precio por persona. */
    private boolean confirmarSeleccion(List<Vuelo> vuelos, ConteoPasajeros pasajeros) {
        t.titulo("TU SELECCIÓN", "");
        BigDecimal total = BigDecimal.ZERO;
        Tabla tabla = new Tabla("Tramo", "Vuelo", "Ruta", "Fecha", "Salida", "Precio").derecha(5);
        for (int i = 0; i < vuelos.size(); i++) {
            Vuelo v = vuelos.get(i);
            total = total.add(v.getValor());
            tabla.fila(i == 0 ? "Ida" : "Regreso", v.getNumero(), v.getOrigen() + " → " + v.getDestino(),
                    Formato.fechaCorta(v.getSalida().toLocalDate()), Formato.hora(v.getSalida()),
                    Formato.precio(v.getValor()));
        }
        tabla.separador().fila("", "", "", "", "Por persona", Estilo.negrita(Formato.precio(total)));
        t.linea(tabla.toString());
        t.linea(Estilo.gris(pasajeros(pasajeros) + ". La tarifa de cada pasajero se calcula al registrar sus datos."));
        return t.confirmar("¿Continuar con la reserva?", true);
    }

    private static String libres(Vuelo v) {
        return v.getAsientosLibres() == 1 ? "1 asiento libre" : v.getAsientosLibres() + " asientos libres";
    }

    private static String estado(Vuelo v, ConteoPasajeros pasajeros) {
        String motivo = BusquedaControlador.motivoNoElegible(v, pasajeros);
        return motivo == null ? "" : "   " + Estilo.amarillo(motivo);
    }

    static String pasajeros(ConteoPasajeros c) {
        StringBuilder sb = new StringBuilder();
        sb.append(c.getAdultos()).append(c.getAdultos() == 1 ? " adulto" : " adultos");
        if (c.getNinos() > 0) {
            sb.append(", ").append(c.getNinos()).append(c.getNinos() == 1 ? " niño" : " niños");
        }
        if (c.getInfantes() > 0) {
            sb.append(", ").append(c.getInfantes()).append(c.getInfantes() == 1 ? " infante" : " infantes");
        }
        return sb.toString();
    }
}
