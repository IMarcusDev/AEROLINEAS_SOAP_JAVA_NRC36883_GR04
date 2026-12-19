package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.controlador.RutasControlador;
import ec.edu.monster.controlador.RutasLogica;
import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.ComparacionRutas;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ResumenRutas;
import ec.edu.monster.modelos.data.Ruta;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Tabla;
import ec.edu.monster.vista.utils.Terminal;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Rutas entre ciudades: compara la duración del vuelo con las alternativas por carretera de OSRM, en una tabla
 * que marca la «MÁS CORTA» y la «MÁS RÁPIDA».
 */
public class RutasView extends Pantalla {

    public RutasView(AplicacionTerminal app, Terminal t) {
        super(app, t);
    }

    // revisado y aprobado por Marcos Escobar
    public void mostrar() {
        List<Ciudad> lista = ciudades();
        if (lista == null) {
            return;
        }
        RutasControlador controlador = app.crearRutasControlador();
        while (true) {
            t.titulo("RUTAS ENTRE CIUDADES", "");
            listarCiudades(lista);
            Ciudad origen = elegirCiudad("Origen", lista, "UIO");
            if (origen == null) {
                return;
            }
            Ciudad destino = elegirCiudad("Destino", lista, null);
            if (destino == null) {
                return;
            }
            String error = RutasControlador.validar(origen, destino);
            if (error != null) {
                t.error(error);
                continue;
            }
            t.procesando();
            Resultado<ComparacionRutas> r = controlador.comparar(origen, destino);
            if (!r.isExito()) {
                fallo(r);
                continue;
            }
            mostrarComparacion(r.getDatos());
            if (!t.confirmar("¿Consultar otra ruta?", false)) {
                return;
            }
        }
    }

    // revisado y aprobado por Marcos Escobar
    private void mostrarComparacion(ComparacionRutas c) {
        t.vacia();
        t.linea(Estilo.negrita(c.getOrigen().getCodigo() + " " + c.getOrigen().getNombre() + "  →  "
                + c.getDestino().getCodigo() + " " + c.getDestino().getNombre())
                + Estilo.gris("  ·  " + Formato.distancia(c.getDistanciaRectaKm()) + " en línea recta"));
        Ruta resaltada = c.rutaResaltada();
        Tabla comparacion = new Tabla("Medio", "Duración", "Distancia").derecha(1, 2);
        comparacion.fila("✈ En avión", c.hayVuelo() ? Formato.duracion(c.getMinutosVuelo()) : "Sin vuelo directo",
                Formato.distancia(c.getDistanciaRectaKm()));
        comparacion.fila("▬ Por carretera", resaltada == null ? Formato.SIN_DATO
                        : Formato.duracion(RutasLogica.minutos(resaltada.getDuracionS())),
                resaltada == null ? Formato.SIN_DATO : Formato.distancia(resaltada.getDistanciaM() / 1000));
        t.linea(comparacion.toString());
        if (resaltada != null && c.hayVuelo()) {
            long diferencia = RutasLogica.minutos(resaltada.getDuracionS()) - c.getMinutosVuelo();
            if (diferencia > 0) {
                t.exito("El avión ahorra " + Formato.duracion(diferencia));
            }
        }
        if (c.getErrorRuta() != null) {
            t.error(c.getErrorRuta());
            return;
        }
        ResumenRutas rutas = c.getRutas();
        if (rutas == null || rutas.getRutas().isEmpty()) {
            t.error(RutasLogica.SIN_RUTA);
            return;
        }
        t.vacia();
        t.linea(Estilo.negrita("Alternativas por carretera"));
        t.linea(alternativas(rutas));
    }

    /** Tabla de alternativas con las etiquetas «MÁS CORTA» y «MÁS RÁPIDA». */
    static String alternativas(ResumenRutas rutas) {
        Tabla tabla = new Tabla("N.º", "Ruta", "Distancia", "Duración", "").derecha(0, 2, 3);
        for (int i = 0; i < rutas.getRutas().size(); i++) {
            Ruta ruta = rutas.getRutas().get(i);
            StringBuilder etiquetas = new StringBuilder();
            if (i == rutas.getMasCorta()) {
                etiquetas.append(Estilo.verde("MÁS CORTA"));
            }
            if (i == rutas.getRecomendada()) {
                etiquetas.append(etiquetas.length() > 0 ? " " : "").append(Estilo.amarillo("MÁS RÁPIDA"));
            }
            tabla.fila(String.valueOf(i + 1), "Ruta " + (i + 1), Formato.distancia(ruta.getDistanciaM() / 1000),
                    Formato.duracion(RutasLogica.minutos(ruta.getDuracionS())), etiquetas.toString());
        }
        return tabla.toString();
    }
}
