package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.controlador.OficinasControlador;
import ec.edu.monster.controlador.RutasLogica;
import ec.edu.monster.modelos.data.Oficina;
import ec.edu.monster.modelos.data.OficinaUbicada;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.utils.Arte;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Tabla;
import ec.edu.monster.vista.utils.Terminal;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Oficinas y aeropuertos de Cóndor. Sin GPS en la terminal, el punto de partida se escribe como latitud y
 * longitud; con él, las oficinas se ordenan por distancia y «Cómo llegar» calcula las rutas con OSRM.
 */
public class OficinasView extends Pantalla {

    public OficinasView(AplicacionTerminal app, Terminal t) {
        super(app, t);
    }

    // revisado y aprobado por Marcos Escobar
    public void mostrar() {
        OficinasControlador controlador = app.crearOficinasControlador();
        t.titulo("OFICINAS", "");
        t.procesando();
        Resultado<List<Oficina>> r = controlador.oficinas();
        if (!r.isExito()) {
            fallo(r);
            return;
        }
        if (r.getDatos().isEmpty()) {
            t.linea(Arte.vacio(RutasLogica.SIN_OFICINAS));
            return;
        }
        List<OficinaUbicada> lista = new ArrayList<>();
        for (Oficina o : r.getDatos()) {
            lista.add(new OficinaUbicada(o, Double.NaN));
        }
        double[] punto = null;
        while (true) {
            t.linea(Estilo.gris(punto == null ? "Ordenadas por nombre" : "Ordenadas por distancia"));
            t.linea(tabla(lista));
            t.linea("U. Ingresar coordenadas para ordenar por distancia");
            t.linea("1–" + lista.size() + ". Cómo llegar a una oficina");
            t.linea("0. Volver");
            String opcion = t.pedir("\nSeleccione una opción");
            if ("0".equals(opcion)) {
                return;
            }
            if ("U".equalsIgnoreCase(opcion)) {
                double[] nuevo = pedirCoordenadas();
                if (nuevo != null) {
                    punto = nuevo;
                    lista = controlador.ordenar(r.getDatos(), punto[0], punto[1]);
                }
                continue;
            }
            int n;
            try {
                n = Integer.parseInt(opcion);
            } catch (NumberFormatException e) {
                n = -1;
            }
            if (n < 1 || n > lista.size()) {
                t.error(Terminal.OPCION_INVALIDA);
                continue;
            }
            if (punto == null) {
                punto = pedirCoordenadas();
                if (punto == null) {
                    continue;
                }
                lista = controlador.ordenar(r.getDatos(), punto[0], punto[1]);
                t.aviso("La lista se ordenó por distancia; elija de nuevo la oficina.");
                continue;
            }
            comoLlegar(controlador, punto, lista.get(n - 1).getOficina());
        }
    }

    private double[] pedirCoordenadas() {
        t.linea(Estilo.gris("Por ejemplo, latitud -0.1807 y longitud -78.4678 (centro de Quito)."));
        double[] punto = OficinasControlador.leerCoordenadas(t.pedir("Latitud"), t.pedir("Longitud"));
        if (punto == null) {
            t.error(RutasLogica.COORDENADAS_INVALIDAS);
        }
        return punto;
    }

    private void comoLlegar(OficinasControlador controlador, double[] punto, Oficina oficina) {
        t.vacia();
        t.linea(Estilo.negrita("Cómo llegar a " + oficina.getNombre()) + Estilo.gris(" · " + oficina.getDireccion()));
        t.procesando();
        Resultado<ResumenRutas> r = controlador.comoLlegar(punto[0], punto[1], oficina);
        if (!r.isExito()) {
            fallo(r);
            return;
        }
        t.linea(RutasView.alternativas(r.getDatos()));
        t.continuar();
    }

    private static String tabla(List<OficinaUbicada> lista) {
        Tabla tabla = new Tabla("N.º", "Oficina", "Tipo", "Ciudad", "Dirección", "Horario", "Teléfono", "Distancia")
                .derecha(0, 7);
        for (int i = 0; i < lista.size(); i++) {
            OficinaUbicada u = lista.get(i);
            Oficina o = u.getOficina();
            tabla.fila(String.valueOf(i + 1), o.getNombre(), o.esAeropuerto() ? "Aeropuerto" : "Oficina", o.getCiudad(),
                    o.getDireccion(), o.getHorario(), o.getTelefono(),
                    u.tieneDistancia() ? Formato.distancia(u.getDistanciaKm()) : "");
        }
        return tabla.toString();
    }
}
