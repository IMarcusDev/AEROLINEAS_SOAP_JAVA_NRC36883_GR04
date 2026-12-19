package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.controlador.ConversionControlador;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.data.ValidacionResultado;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Recuadro;
import ec.edu.monster.vista.utils.Terminal;
import java.util.List;
import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/** Convertir moneda desde USD, con sesión iniciada; el valor es informativo y las compras se cobran en USD. */
public class ConversionView extends Pantalla {

    public ConversionView(AplicacionTerminal app, Terminal t) {
        super(app, t);
    }

    // revisado y aprobado por Marcos Escobar
    public void mostrar() {
        if (!exigirSesion("Inicie sesión para convertir importes")) {
            return;
        }
        ConversionControlador controlador = app.crearConversionControlador();
        t.titulo("CONVERTIR MONEDA", "");
        t.procesando();
        Resultado<List<String>> r = controlador.monedas();
        if (!r.isExito()) {
            fallo(r);
            return;
        }
        List<String> monedas = r.getDatos();
        while (true) {
            String importe = t.pedir("Importe en USD (0 = volver)");
            if ("0".equals(importe)) {
                return;
            }
            t.linea(Estilo.gris("Monedas: " + String.join(" · ", monedas)));
            String moneda = t.pedir("Moneda destino [EUR]").toUpperCase(Locale.ROOT);
            if (moneda.isEmpty()) {
                moneda = "EUR";
            }
            ValidacionResultado validacion = ConversionControlador.validar(importe, moneda, monedas);
            if (!validacion.isValido()) {
                t.error(validacion.getMensaje());
                continue;
            }
            t.procesando();
            Resultado<Conversion> c = controlador.convertir(importe, moneda, monedas);
            if (!c.isExito()) {
                if (fallo(c)) {
                    return;
                }
                continue;
            }
            Conversion datos = c.getDatos();
            t.linea(Recuadro.de(Recuadro.Marco.SIMPLE, "Conversión", 40, List.of(
                    Estilo.negrita(Formato.importe(datos.getImporte(), datos.getMonedaOrigen()) + "  =  "
                            + Formato.importe(datos.getConvertido(), datos.getMonedaDestino())),
                    Estilo.gris("1 USD = " + Formato.tasa(datos.getTasa()) + " " + datos.getMonedaDestino()),
                    Estilo.gris("Valor informativo; las compras se cobran en USD."))));
            if (!t.confirmar("¿Convertir otro importe?", false)) {
                return;
            }
        }
    }
}
