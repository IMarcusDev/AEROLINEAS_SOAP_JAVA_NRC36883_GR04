package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.controlador.MisViajesControlador;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.utils.Arte;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Tabla;
import ec.edu.monster.vista.utils.Terminal;
import java.util.ArrayList;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/** Mis viajes: las compras del cliente por código de reserva, separadas en próximas y pasadas. */
public class MisViajesView extends Pantalla {

    public MisViajesView(AplicacionTerminal app, Terminal t) {
        super(app, t);
    }

    // revisado y aprobado por Marcos Escobar
    public void mostrar() {
        if (!exigirSesion("Inicie sesión para ver sus viajes")) {
            return;
        }
        MisViajesControlador controlador = app.crearMisViajesControlador();
        while (true) {
            t.titulo("MIS VIAJES", estadoReserva(app.crearCarritoControlador()));
            t.procesando();
            Resultado<MisViajesControlador.Viajes> r = controlador.listar();
            if (!r.isExito()) {
                fallo(r);
                return;
            }
            MisViajesControlador.Viajes viajes = r.getDatos();
            if (viajes.vacio()) {
                t.linea(Arte.vacio("Aún no tiene viajes. Sus compras aparecerán aquí con sus pases de abordar."));
                t.continuar();
                return;
            }
            List<Factura> numeradas = new ArrayList<>();
            seccion("Próximos", viajes.getProximos(), numeradas);
            seccion("Pasados", viajes.getPasados(), numeradas);
            int n = t.pedirEntero("\nNúmero del viaje para ver su factura (0 = volver)", 0, numeradas.size(), 0);
            if (n == 0) {
                return;
            }
            t.procesando();
            Resultado<Factura> factura = controlador.factura(numeradas.get(n - 1).getNumero());
            if (!factura.isExito()) {
                if (fallo(factura)) {
                    return;
                }
                continue;
            }
            new FacturaView(app, t).mostrar(factura.getDatos(), false);
        }
    }

    private void seccion(String titulo, List<Factura> facturas, List<Factura> numeradas) {
        t.vacia();
        t.linea(Estilo.negrita(titulo));
        if (facturas.isEmpty()) {
            t.linea(Arte.vacio("Sin viajes " + titulo.toLowerCase(java.util.Locale.ROOT)));
            return;
        }
        Tabla tabla = new Tabla("N.º", "Reserva", "Vuelo", "Ruta", "Salida", "Total", "Pago").derecha(0, 5);
        for (Factura f : facturas) {
            numeradas.add(f);
            tabla.fila(String.valueOf(numeradas.size()), Estilo.negrita(f.getCodigoReserva()), f.getNumeroVuelo(),
                    f.getOrigen() + " → " + f.getDestino(), Formato.fechaHora(f.getSalida()), Formato.precio(f.getTotal()),
                    f.aCredito() ? "Crédito " + f.getPlazoMeses() + " m" : "Contado");
        }
        t.linea(tabla.toString());
    }
}
