package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.modelos.data.Boleto;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.utils.Arte;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Recuadro;
import ec.edu.monster.vista.utils.Terminal;
import ec.edu.monster.vista.utils.Texto;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// revisado y aprobado por Marcos Escobar
/**
 * Generar y Consultar Factura: el código de reserva, el detalle con IVA, la forma de pago, las cuotas y un pase
 * de abordar por pasajero y vuelo, con embarque 30 minutos antes de la salida, puerta «—», grupo de abordaje y
 * el texto del código QR. La celebración aparece una sola vez, al llegar desde el pago.
 */
public class FacturaView extends Pantalla {

    static final int MINUTOS_EMBARQUE = 30;

    public FacturaView(AplicacionTerminal app, Terminal t) {
        super(app, t);
    }

    // revisado y aprobado por Marcos Escobar
    public void mostrar(Factura factura, boolean celebrar) {
        t.titulo("TU COMPRA", "");
        if (celebrar) {
            t.linea(Arte.confeti());
            t.linea(Arte.monstruo(Estilo.verde("¡Compra confirmada! Buen viaje.")));
            t.linea(Arte.confeti());
            t.exito("Compra confirmada");
        }
        t.vacia();
        t.linea(Recuadro.de(Recuadro.Marco.DOBLE, "Código de reserva", 40, List.of(
                Texto.centrar(Estilo.negrita(Texto.espaciado(factura.getCodigoReserva())), 40),
                Texto.centrar(Estilo.gris("Factura N.º " + factura.getNumero()
                        + (factura.getFecha() == null ? "" : " · " + Formato.fechaHora(factura.getFecha()))), 40))));
        t.vacia();
        t.linea(Estilo.negrita("Detalle de la compra"));
        t.linea(PagoView.detalle(factura.getDetalle(), factura.getSubtotal(), factura.getIva(), factura.getTotal()));
        String moneda = factura.getMonedaReferencia();
        if (moneda != null && !moneda.isEmpty() && !Formato.MONEDA_BASE.equalsIgnoreCase(moneda)
                && factura.getTotalReferencia() != null) {
            t.linea("Moneda de referencia: " + Estilo.negrita(Formato.importe(factura.getTotalReferencia(), moneda))
                    + Estilo.gris(" · Tasa " + Formato.tasa(factura.getTasa()) + " por USD"));
        }
        t.linea("Forma de pago: " + Estilo.negrita(factura.aCredito()
                ? "A crédito en " + factura.getPlazoMeses() + " cuotas · Cuota " + Formato.precio(factura.getValorCuota())
                : "Al contado"));
        if (factura.aCredito() && !factura.getCuotas().isEmpty()) {
            t.linea(PagoView.cuotas(factura.getCuotas(), null, null, null));
        }
        List<Boleto> boletos = factura.getBoletos();
        if (!boletos.isEmpty()) {
            t.vacia();
            t.linea(Estilo.negrita("Pases de abordar"));
            for (int i = 0; i < boletos.size(); i++) {
                t.linea(pase(boletos.get(i), i + 1, boletos.size()));
            }
        }
        t.continuar();
    }

    // revisado y aprobado por Marcos Escobar
    /** El pase en un recuadro redondeado, con el talón separado por la línea perforada. */
    static String pase(Boleto b, int numero, int total) {
        List<String> lineas = new ArrayList<>();
        lineas.add(Estilo.marca("VIAJECITOS") + Estilo.gris(" × ") + "Aerolíneas Cóndor"
                + Estilo.gris("   Pase " + numero + " de " + total));
        lineas.add(Recuadro.DIVISORIA);
        lineas.add(Estilo.negrita(b.getOrigen() + "   ──────✈──────   " + b.getDestino()));
        lineas.add(Estilo.gris(Formato.hora(b.getSalida()) + "                    " + Formato.hora(b.getLlegada())));
        lineas.add("");
        lineas.add(dato("Pasajero", b.getPasajero()) + "  " + Estilo.gris(b.getTipo() == null ? ""
                : b.getTipo().getEtiqueta()));
        String asiento = b.esInfante() ? "En brazos" : b.getAsiento() == null || b.getAsiento().isEmpty()
                ? Formato.SIN_DATO : b.getAsiento();
        String embarque = b.getSalida() == null ? Formato.SIN_DATO
                : Formato.hora(b.getSalida().minusMinutes(MINUTOS_EMBARQUE));
        lineas.add(dato("Vuelo", b.getNumeroVuelo()) + "   " + dato("Fecha", b.getSalida() == null ? Formato.SIN_DATO
                : Formato.fechaCorta(b.getSalida().toLocalDate())) + "   " + dato("Embarque", embarque));
        lineas.add(dato("Asiento", asiento) + "   " + dato("Clase", clase(b.getClase())) + "   "
                + dato("Puerta", Formato.SIN_DATO) + "   " + dato("Grupo",
                b.getGrupoAbordaje() > 0 ? String.valueOf(b.getGrupoAbordaje()) : Formato.SIN_DATO));
        if (b.esInfante() && b.getAcompanante() != null && !b.getAcompanante().isEmpty()) {
            lineas.add(Estilo.amarillo("En brazos · " + b.getAcompanante()));
        }
        lineas.add(Recuadro.PERFORADA);
        lineas.add(dato("Reserva", b.getCodigoReserva()) + "   " + dato("Boleto", String.valueOf(b.getId())));
        lineas.add(dato("QR", b.getCodigoQr()));
        return Recuadro.de(Recuadro.Marco.REDONDO, null, 56, lineas);
    }

    private static String dato(String etiqueta, String valor) {
        return Estilo.gris(etiqueta + " ") + Estilo.negrita(valor == null || valor.isEmpty() ? Formato.SIN_DATO : valor);
    }

    /** «ECONÓMICA» o «PREFERENTE»; vacío para el infante, que no tiene clase. */
    static String clase(String clase) {
        if (clase == null || clase.isEmpty()) {
            return "";
        }
        return "PREFERENTE".equals(clase.toUpperCase(Locale.ROOT)) ? "PREFERENTE" : "ECONÓMICA";
    }
}
