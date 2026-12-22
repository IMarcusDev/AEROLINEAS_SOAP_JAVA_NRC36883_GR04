package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.controlador.BusquedaControlador;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.utils.Tabla;
import ec.edu.monster.vista.utils.Terminal;
import java.util.List;

final class CatalogoVuelosView extends Pantalla {

    private final BusquedaControlador busqueda;

    CatalogoVuelosView(AplicacionTerminal app, Terminal t) {
        super(app, t);
        busqueda = app.crearBusquedaControlador();
    }

    Vuelo elegir() {
        t.titulo("VUELOS DISPONIBLES", estadoReserva(app.crearCarritoControlador()));
        t.procesando();
        Resultado<List<Vuelo>> resultado = busqueda.vuelosDisponibles();
        if (!resultado.isExito()) {
            fallo(resultado);
            return null;
        }
        List<Vuelo> disponibles = resultado.getDatos();
        if (disponibles.isEmpty()) {
            t.aviso("Por ahora no hay vuelos disponibles.");
            return null;
        }
        busqueda.ciudades();
        String filtro = "";
        while (true) {
            List<Vuelo> encontrados = busqueda.filtrarVuelos(disponibles, filtro);
            if (encontrados.isEmpty()) {
                t.aviso("No hay vuelos que coincidan con «" + filtro + "».");
            } else {
                mostrar(encontrados);
            }
            String opcion = t.pedir("Filtre por ciudad, fecha o vuelo (Enter = todos, #n = usar ruta y fecha, 0 = volver)");
            if ("0".equals(opcion)) {
                return null;
            }
            if (opcion.matches("#[0-9]+")) {
                Integer numero = leerNumero(opcion.substring(1));
                if (numero != null && numero > 0 && numero <= encontrados.size()) {
                    return encontrados.get(numero - 1);
                }
                t.error(Terminal.OPCION_INVALIDA);
            } else {
                filtro = opcion;
            }
        }
    }

    private void mostrar(List<Vuelo> vuelos) {
        Tabla tabla = new Tabla("N.º", "Vuelo", "Origen", "Destino", "Salida", "Llegada", "Libres", "Precio")
                .derecha(0, 6, 7);
        for (int i = 0; i < vuelos.size(); i++) {
            Vuelo vuelo = vuelos.get(i);
            tabla.fila("#" + (i + 1), vuelo.getNumero(), ciudad(vuelo.getOrigen()), ciudad(vuelo.getDestino()),
                    Formato.fechaHora(vuelo.getSalida()), Formato.hora(vuelo.getLlegada()),
                    String.valueOf(vuelo.getAsientosLibres()), Formato.precio(vuelo.getValor()));
        }
        t.linea(tabla.toString());
    }

    private static Integer leerNumero(String texto) {
        try {
            return Integer.valueOf(texto);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
