package ec.edu.monster.vista;

import ec.edu.monster.AplicacionTerminal;
import ec.edu.monster.config.SoapConfig;
import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.modelos.data.Amortizacion;
import ec.edu.monster.modelos.data.Carrito;
import ec.edu.monster.modelos.data.Conversion;
import ec.edu.monster.modelos.data.Cuota;
import ec.edu.monster.modelos.data.Factura;
import ec.edu.monster.modelos.data.LineaFactura;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.modelos.enums.FormaPago;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.utils.Estilo;
import ec.edu.monster.vista.utils.Tabla;
import ec.edu.monster.vista.utils.Terminal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

// revisado y aprobado por Marcos Escobar
/**
 * Pagar Carrito: desglose por pasajero y vuelo, IVA, equivalente en la moneda de referencia y, a crédito, la
 * tabla de amortización del total con IVA. El pago pide confirmación y usa la clave de idempotencia del
 * controlador, de modo que repetirlo tras un fallo de red devuelve la misma factura.
 */
public class PagoView extends Pantalla {

    /** Plazo inicial del móvil. */
    private static final int PLAZO_INICIAL = Math.max(SoapConfig.PLAZO_MINIMO, Math.min(6, SoapConfig.PLAZO_MAXIMO));

    private final CarritoControlador carrito;
    private FormaPago forma = FormaPago.CONTADO;
    private int plazo = PLAZO_INICIAL;
    private Amortizacion amortizacion;
    private String moneda = Formato.MONEDA_BASE;
    private Conversion equivalente;

    public PagoView(AplicacionTerminal app, Terminal t) {
        super(app, t);
        this.carrito = app.crearCarritoControlador();
    }

    // revisado y aprobado por Marcos Escobar
    CompraFlujo.Paso mostrar() {
        t.procesando();
        Resultado<Carrito> r = carrito.consultar();
        if (!r.isExito()) {
            return fallo(r) ? CompraFlujo.Paso.MENU : CompraFlujo.Paso.ATRAS;
        }
        if (!r.getDatos().isListoParaPagar()) {
            t.error(AsientosView.FALTAN_ASIENTOS);
            return CompraFlujo.Paso.ATRAS;
        }
        while (true) {
            if (reservaVencida(carrito)) {
                return CompraFlujo.Paso.MENU;
            }
            Carrito actual = carrito.actual();
            pintar(actual);
            t.linea("1. Pagar al contado");
            t.linea("2. Pagar a crédito (" + SoapConfig.PLAZO_MINIMO + " a " + SoapConfig.PLAZO_MAXIMO + " meses)");
            t.linea("3. Moneda de referencia");
            t.linea("4. " + Estilo.negrita("Pagar " + Formato.precio(actual.getTotal())));
            t.linea("0. Volver a los asientos");
            String opcion = t.pedir("\nSeleccione una opción");
            switch (opcion) {
                case "1":
                    forma = FormaPago.CONTADO;
                    break;
                case "2":
                    if (credito()) {
                        return CompraFlujo.Paso.MENU;
                    }
                    break;
                case "3":
                    if (elegirMoneda()) {
                        return CompraFlujo.Paso.MENU;
                    }
                    break;
                case "4":
                    CompraFlujo.Paso paso = pagar(actual);
                    if (paso != null) {
                        return paso;
                    }
                    break;
                case "0":
                    return CompraFlujo.Paso.ATRAS;
                default:
                    t.error(Terminal.OPCION_INVALIDA);
            }
        }
    }

    // revisado y aprobado por Marcos Escobar
    private void pintar(Carrito actual) {
        t.titulo("RESUMEN Y PAGO", estadoReserva(carrito));
        t.linea(Estilo.negrita("Detalle de la compra"));
        t.linea(detalle(actual.getLineas(), actual.getSubtotal(), actual.getIva(), actual.getTotal()));
        if (equivalente != null && !Formato.MONEDA_BASE.equals(moneda)) {
            t.linea("Moneda de referencia: Equivale a " + Estilo.negrita(Formato.importe(equivalente.getConvertido(),
                    moneda)) + Estilo.gris(" · Tasa " + Formato.tasa(equivalente.getTasa()) + " por USD"));
        }
        t.vacia();
        if (forma == FormaPago.CONTADO || amortizacion == null) {
            t.linea("Forma de pago: " + Estilo.negrita("Contado"));
        } else {
            t.linea("Forma de pago: " + Estilo.negrita("Crédito") + " · " + amortizacion.getPlazoMeses()
                    + " cuotas de " + Estilo.negrita(Formato.precio(amortizacion.getValorCuota()))
                    + Estilo.gris(" · Tasa anual " + porcentaje(amortizacion.getTasaAnual())));
            t.linea(Estilo.negrita("Tabla de amortización"));
            t.linea(cuotas(amortizacion.getCuotas(), amortizacion.totalInteres(), amortizacion.totalCapital(),
                    amortizacion.totalPagado()));
        }
        t.vacia();
    }

    /** Pide el plazo y consulta la tabla; devuelve true si hay que volver al menú. */
    private boolean credito() {
        int pedido = t.pedirEntero("Plazo en meses", SoapConfig.PLAZO_MINIMO, SoapConfig.PLAZO_MAXIMO, plazo);
        t.procesando();
        Resultado<Amortizacion> r = carrito.amortizacion(pedido);
        if (!r.isExito()) {
            return fallo(r);
        }
        plazo = pedido;
        amortizacion = r.getDatos();
        forma = FormaPago.CREDITO;
        return false;
    }

    private boolean elegirMoneda() {
        String[] monedas = SoapConfig.MONEDAS;
        for (int i = 0; i < monedas.length; i++) {
            t.linea("  " + (i + 1) + ". " + monedas[i]);
        }
        int n = t.pedirEntero("Moneda de referencia", 1, monedas.length, 1);
        String elegida = monedas[n - 1];
        if (Formato.MONEDA_BASE.equals(elegida)) {
            moneda = elegida;
            equivalente = null;
            return false;
        }
        t.procesando();
        Resultado<Conversion> r = carrito.equivalente(elegida);
        if (!r.isExito()) {
            return fallo(r);
        }
        moneda = elegida;
        equivalente = r.getDatos();
        return false;
    }

    // revisado y aprobado por Marcos Escobar
    /** Confirma y paga; devuelve el paso siguiente o null si se queda en el resumen. */
    private CompraFlujo.Paso pagar(Carrito actual) {
        String total = Formato.precio(actual.getTotal());
        boolean aCredito = forma == FormaPago.CREDITO && amortizacion != null;
        t.vacia();
        t.linea(aCredito ? "Se financiarán " + total + " a crédito en " + amortizacion.getPlazoMeses()
                + " cuotas de " + Formato.precio(amortizacion.getValorCuota()) + "."
                : "Se cobrarán " + total + " al contado.");
        if (!t.confirmar("¿Confirmar pago?", false)) {
            return null;
        }
        t.procesando();
        Resultado<Factura> r = carrito.pagar(aCredito ? FormaPago.CREDITO : FormaPago.CONTADO, plazo, moneda);
        if (!r.isExito()) {
            return fallo(r) ? CompraFlujo.Paso.MENU : null;
        }
        new FacturaView(app, t).mostrar(r.getDatos(), true);
        return CompraFlujo.Paso.SIGUIENTE;
    }

    // ------------------------------------------------------------------ tablas compartidas con la factura

    // revisado y aprobado por Marcos Escobar
    /** Una fila por pasajero y vuelo con tarifa, descuento, recargo y subtotal; al final subtotal, IVA y total. */
    static String detalle(List<LineaFactura> lineas, BigDecimal subtotal, BigDecimal iva, BigDecimal total) {
        Tabla tabla = new Tabla("Pasajero", "Vuelo", "Tipo", "Asiento", "Tarifa", "Descuento", "Recargo", "Subtotal")
                .derecha(4, 5, 6, 7);
        for (LineaFactura l : lineas) {
            String asiento = l.getAsiento() != null && !l.getAsiento().isEmpty() ? l.getAsiento()
                    : l.getTipo() == TipoPasajero.INFANTE ? "En brazos" : Formato.SIN_DATO;
            tabla.fila(l.getPasajero(), l.getNumeroVuelo() + " " + l.getOrigen() + "→" + l.getDestino(),
                    l.getTipo() == null ? "" : l.getTipo().getEtiqueta(), asiento, Formato.precio(l.getTarifaBase()),
                    positivo(l.getDescuento()) ? "−" + Formato.precio(l.getDescuento()) : "",
                    positivo(l.getRecargo()) ? "+" + Formato.precio(l.getRecargo()) : "",
                    Formato.precio(l.getSubtotal()));
        }
        tabla.separador();
        tabla.fila("Subtotal", "", "", "", "", "", "", Formato.precio(subtotal));
        tabla.fila("IVA " + porcentajeIva(subtotal, iva), "", "", "", "", "", "", Formato.precio(iva));
        tabla.fila("Total", "", "", "", "", "", "", Formato.precio(total)).resaltar();
        return tabla.toString();
    }

    /** Tabla de cuotas con los totales de interés, capital y pago. */
    static String cuotas(List<Cuota> cuotas, BigDecimal interes, BigDecimal capital, BigDecimal pagado) {
        Tabla tabla = new Tabla("N.º", "Fecha", "Cuota", "Interés", "Capital", "Saldo").derecha(0, 2, 3, 4, 5);
        for (Cuota c : cuotas) {
            tabla.fila(String.valueOf(c.getNumero()), Terminal.fecha(c.getFechaPago()),
                    Formato.monto(c.getValor(), Formato.MONEDA_BASE), Formato.monto(c.getInteres(), Formato.MONEDA_BASE),
                    Formato.monto(c.getCapital(), Formato.MONEDA_BASE), Formato.monto(c.getSaldo(), Formato.MONEDA_BASE));
        }
        if (interes != null) {
            tabla.separador();
            tabla.fila("", "Interés total", "", Formato.monto(interes, Formato.MONEDA_BASE), "", "");
            tabla.fila("", "Capital", "", "", Formato.monto(capital, Formato.MONEDA_BASE), "");
            tabla.fila("", "Total a pagar", Formato.monto(pagado, Formato.MONEDA_BASE), "", "", "").resaltar();
        }
        return tabla.toString();
    }

    /** IVA sobre el subtotal, como «15 %». */
    static String porcentajeIva(BigDecimal subtotal, BigDecimal iva) {
        if (subtotal == null || iva == null || subtotal.signum() == 0) {
            return "";
        }
        return iva.multiply(BigDecimal.valueOf(100)).divide(subtotal, 0, RoundingMode.HALF_UP).toPlainString() + " %";
    }

    /** 0.165 → «16,5 %». */
    static String porcentaje(BigDecimal tasa) {
        return tasa == null ? Formato.SIN_DATO : Formato.tasa(tasa.multiply(BigDecimal.valueOf(100))) + " %";
    }

    private static boolean positivo(BigDecimal valor) {
        return valor != null && valor.signum() > 0;
    }
}
