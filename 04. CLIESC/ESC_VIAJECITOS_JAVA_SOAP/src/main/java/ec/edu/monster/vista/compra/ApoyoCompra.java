package ec.edu.monster.vista.compra;

import ec.edu.monster.modelos.data.Cuota;
import ec.edu.monster.modelos.data.LineaFactura;
import ec.edu.monster.modelos.enums.TipoPasajero;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Navegador;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

// revisado y aprobado por Marcos Escobar
/**
 * Piezas comunes de Pasajeros, Asientos, Pago y la factura: las tablas del desglose y de las cuotas (las mismas
 * columnas de PagoView en la consola), los porcentajes y la salida a Inicio cuando la reserva ya no existe.
 */
final class ApoyoCompra {

    static final String[] COLUMNAS_DETALLE = {"Pasajero", "Vuelo", "Tipo", "Asiento", "Tarifa", "Descuento",
        "Recargo", "Subtotal"};
    static final String[] COLUMNAS_CUOTAS = {"N.º", "Fecha", "Cuota", "Interés", "Capital", "Saldo"};

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("d/M/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private ApoyoCompra() { }

    // revisado y aprobado por Marcos Escobar
    /** La reserva venció o ya no existe: se vuelve a Inicio con el mensaje en rojo, como el menú de la consola. */
    static void alInicio(Navegador navegador, String mensaje) {
        navegador.mostrar(Claves.INICIO);
        navegador.getPantallaActual().mostrarError(mensaje);
    }

    // revisado y aprobado por Marcos Escobar
    /** Tabla de solo lectura con las columnas numéricas alineadas a la derecha. */
    static JTable tabla(String nombre, String[] columnas, int... derecha) {
        DefaultTableModel modelo = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        JTable tabla = new JTable(modelo);
        tabla.setName(nombre);
        tabla.setRowHeight(24);
        tabla.setFillsViewportHeight(true);
        tabla.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer aDerecha = new DefaultTableCellRenderer();
        aDerecha.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int c : derecha) {
            tabla.getColumnModel().getColumn(c).setCellRenderer(aDerecha);
        }
        return tabla;
    }

    static JTable tablaDetalle(String nombre) {
        return tabla(nombre, COLUMNAS_DETALLE, 4, 5, 6, 7);
    }

    static JTable tablaCuotas(String nombre) {
        return tabla(nombre, COLUMNAS_CUOTAS, 0, 2, 3, 4, 5);
    }

    // revisado y aprobado por Marcos Escobar
    /** Una fila por pasajero y vuelo: tarifa, descuento de niño o infante, recargo preferente y subtotal. */
    static void llenarDetalle(JTable tabla, List<LineaFactura> lineas) {
        DefaultTableModel modelo = (DefaultTableModel) tabla.getModel();
        modelo.setRowCount(0);
        for (LineaFactura l : lineas) {
            modelo.addRow(new Object[] {l.getPasajero(), l.getNumeroVuelo() + " " + l.getOrigen() + "→"
                + l.getDestino(), l.getTipo() == null ? "" : l.getTipo().getEtiqueta(), asiento(l),
                Formato.precio(l.getTarifaBase()),
                positivo(l.getDescuento()) ? "−" + Formato.precio(l.getDescuento()) : "",
                positivo(l.getRecargo()) ? "+" + Formato.precio(l.getRecargo()) : "",
                Formato.precio(l.getSubtotal())});
        }
    }

    // revisado y aprobado por Marcos Escobar
    static void llenarCuotas(JTable tabla, List<Cuota> cuotas) {
        DefaultTableModel modelo = (DefaultTableModel) tabla.getModel();
        modelo.setRowCount(0);
        for (Cuota c : cuotas) {
            modelo.addRow(new Object[] {String.valueOf(c.getNumero()), fecha(c.getFechaPago()),
                Formato.monto(c.getValor(), Formato.MONEDA_BASE), Formato.monto(c.getInteres(), Formato.MONEDA_BASE),
                Formato.monto(c.getCapital(), Formato.MONEDA_BASE), Formato.monto(c.getSaldo(), Formato.MONEDA_BASE)});
        }
    }

    /** Desplazable con el alto de las filas visibles (como máximo las indicadas). */
    static JScrollPane desplazable(JTable tabla, int filasVisibles) {
        JScrollPane s = new JScrollPane(tabla);
        int filas = Math.max(1, Math.min(filasVisibles, Math.max(1, tabla.getRowCount())));
        s.setPreferredSize(new Dimension(760, filas * tabla.getRowHeight() + 30));
        return s;
    }

    static void ajustarAlto(JScrollPane s, JTable tabla, int maximo) {
        int filas = Math.max(1, Math.min(maximo, tabla.getRowCount()));
        s.setPreferredSize(new Dimension(760, filas * tabla.getRowHeight() + 30));
        s.revalidate();
    }

    static String asiento(LineaFactura l) {
        if (l.getAsiento() != null && !l.getAsiento().isEmpty()) {
            return l.getAsiento();
        }
        return l.getTipo() == TipoPasajero.INFANTE ? "En brazos" : Formato.SIN_DATO;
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

    // revisado y aprobado por Marcos Escobar
    /** Lee «14/05/1990» (también «14/5/1990»); null si el texto está vacío o no es una fecha real. */
    static LocalDate leerFecha(String texto) {
        if (texto == null || texto.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim(), FORMATO_FECHA);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** «20/12/2026». */
    static String fecha(LocalDate fecha) {
        return fecha == null ? Formato.SIN_DATO : String.format(Locale.ROOT, "%02d/%02d/%04d", fecha.getDayOfMonth(),
                fecha.getMonthValue(), fecha.getYear());
    }

    static JPanel fila(int espacio, Component... componentes) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, espacio, 0));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (Component c : componentes) {
            p.add(c);
        }
        return p;
    }

    private static boolean positivo(BigDecimal valor) {
        return valor != null && valor.signum() > 0;
    }
}
