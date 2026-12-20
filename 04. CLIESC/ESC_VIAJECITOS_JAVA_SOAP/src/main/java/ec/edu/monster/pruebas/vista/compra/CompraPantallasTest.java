package ec.edu.monster.pruebas.vista.compra;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.AplicacionEscritorio;
import ec.edu.monster.modelos.data.ConteoPasajeros;
import ec.edu.monster.modelos.data.Sesion;
import ec.edu.monster.modelos.data.SolicitudBusqueda;
import ec.edu.monster.modelos.enums.Perfil;
import ec.edu.monster.pruebas.apoyo.Componentes;
import ec.edu.monster.pruebas.apoyo.Datos;
import ec.edu.monster.pruebas.apoyo.DialogosFalsos;
import ec.edu.monster.pruebas.apoyo.EjecutorManual;
import ec.edu.monster.pruebas.apoyo.RespuestasCarrito;
import ec.edu.monster.pruebas.apoyo.RespuestasServidor;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import ec.edu.monster.vista.PanelPrincipal;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.Pases;
import ec.edu.monster.vista.base.Tema;
import ec.edu.monster.vista.compra.PagoPantalla;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// revisado y aprobado por Marcos Escobar
/**
 * Pasajeros, Asientos, Pago y la factura sin monitor, contra el servidor Cóndor en memoria (TransporteFalso) con
 * las respuestas grabadas de la compra de ana en CO103 (7B y 7A, PNR FASJMR).
 */
class CompraPantallasTest {

    private RespuestasServidor servidor;
    private AplicacionEscritorio app;
    private DialogosFalsos dialogos;
    private PanelPrincipal panel;

    @BeforeEach
    void preparar() {
        servidor = new RespuestasServidor();
        app = servidor.app();
        dialogos = new DialogosFalsos();
        panel = new PanelPrincipal(app, dialogos, new EjecutorManual());
        app.getSesion().iniciar(new Sesion("tok-ana", Perfil.CLIENTE, "ana"));
    }

    @AfterEach
    void cerrar() {
        servidor.cerrar();
    }

    // ------------------------------------------------------------------ apoyo

    private Pantalla actual() {
        return panel.getPantallaActual();
    }

    private <T extends Component> T en(String nombre, Class<T> tipo) {
        return Componentes.buscar(actual(), nombre, tipo);
    }

    private static void salirDe(JComponent campo) {
        FocusEvent evento = new FocusEvent(campo, FocusEvent.FOCUS_LOST);
        for (FocusListener l : campo.getFocusListeners()) {
            l.focusLost(evento);
        }
    }

    /** Carrito del servidor con los pasajeros de RespuestasCarrito (Ana y Mateo) y sin asientos retenidos. */
    private static String sinAsientos(String operacion) {
        return RespuestasCarrito.asignado(operacion).replaceAll("<asignaciones>.*?</asignaciones>", "")
                .replace("<vence>2026-12-18T17:39:29</vence>", "")
                .replace("<segundosRestantes>600</segundosRestantes>", "<segundosRestantes>0</segundosRestantes>")
                .replace("<listoParaPagar>true</listoParaPagar>", "<listoParaPagar>false</listoParaPagar>");
    }

    /** Abre el carrito con CO103 (la respuesta indicada para crearCarrito) y la búsqueda con esos pasajeros. */
    private void abrirCarrito(String crear, ConteoPasajeros conteo) {
        app.getViaje().nuevaBusqueda(new SolicitudBusqueda("UIO", "GYE", LocalDate.of(2026, 12, 20), null, conteo));
        servidor.responder("crearCarrito", crear);
        assertTrue(app.crearCarritoControlador().iniciar(List.of(Datos.vuelo(3, "CO103", "178.00", 89, null,
                LocalDateTime.of(2026, 12, 20, 17, 0)))).isExito());
    }

    private void abrirPasajeros(ConteoPasajeros conteo) {
        abrirCarrito(RespuestasCarrito.conTramo("crearCarrito", RespuestasCarrito.ID), conteo);
        assertTrue(panel.mostrar(Claves.PASAJEROS));
    }

    private void abrirAsientos() {
        abrirCarrito(sinAsientos("crearCarrito"), new ConteoPasajeros(1, 1, 0));
        servidor.responder("listarAsientosCarrito", RespuestasCarrito.mapa());
        assertTrue(panel.mostrar(Claves.ASIENTOS));
        assertEquals(Claves.ASIENTOS, actual().clave());
    }

    private void abrirPago() {
        abrirCarrito(RespuestasCarrito.asignado("crearCarrito"), new ConteoPasajeros(1, 1, 0));
        assertTrue(panel.mostrar(Claves.PAGO));
        assertEquals(Claves.PAGO, actual().clave());
    }

    private JToggleButton asiento(String codigo) {
        return en("asiento-" + codigo, JToggleButton.class);
    }

    private static String mapaCon7AOcupado() {
        return RespuestasCarrito.mapa().replace("<codigo>7A</codigo><clase>ECONOMICA</clase><ocupado>false</ocupado>"
                + "<estado>LIBRE</estado>", "<codigo>7A</codigo><clase>ECONOMICA</clase><ocupado>true</ocupado>"
                + "<estado>OCUPADO</estado>");
    }

    // ------------------------------------------------------------------ Pasajeros (S4)

    @Test
    void pasajerosMuestraUnaTarjetaPorPasajeroConSuTipoYYoTambienViajoSoloEnElPrimerAdulto() {
        abrirPasajeros(new ConteoPasajeros(2, 1, 1));
        assertEquals(Claves.PASAJEROS, actual().clave());
        assertNotNull(en("pasajero-4", JPanel.class));
        assertNull(Componentes.buscarOpcional(actual(), "pasajero-5", JPanel.class));
        assertTrue(en("tipo-1", JLabel.class).getText().startsWith("Adulto"));
        assertTrue(en("tipo-3", JLabel.class).getText().startsWith("Niño"));
        assertTrue(en("tipo-4", JLabel.class).getText().startsWith("Infante"));
        assertNotNull(en("titular-1", JCheckBox.class));
        assertNull(Componentes.buscarOpcional(actual(), "titular-2", JCheckBox.class));
        assertTrue(en("acompanante-4", JComboBox.class).isVisible());
        assertFalse(en("acompanante-1", JComboBox.class).isVisible());
        assertTrue(en("primerVuelo", JLabel.class).getText().contains("2026"), en("primerVuelo", JLabel.class).getText());
    }

    @Test
    void laCedulaSeValidaAlSalirDelCampoYElErrorQuedaEnRojoBajoElCampo() {
        abrirPasajeros(new ConteoPasajeros(1, 0, 0));
        JTextField documento = en("documento-1", JTextField.class);
        documento.setText("1710034066");
        salirDe(documento);
        JLabel error = en("errorDocumento-1", JLabel.class);
        assertEquals("Cédula no válida", error.getText());
        assertEquals(Tema.ERROR, error.getForeground());
        documento.setText("1710034065");
        salirDe(documento);
        assertEquals(" ", error.getText());
        en("tipoDocumento-1", JComboBox.class).setSelectedIndex(1);
        documento.setText("AB1");
        salirDe(documento);
        assertEquals("Pasaporte no válido", error.getText());
    }

    @Test
    void elInfanteSinAdultoNoSeEnviaYSeMarcaSuCampoConservandoLosDatos() {
        abrirPasajeros(new ConteoPasajeros(1, 0, 1));
        en("titular-1", JCheckBox.class).doClick();
        en("nacimiento-1", JTextField.class).setText("14/05/1990");
        en("nombres-2", JTextField.class).setText("Emilia Torres");
        en("tipoDocumento-2", JComboBox.class).setSelectedIndex(1);
        en("documento-2", JTextField.class).setText("AB12345");
        JTextField nacimiento = en("nacimiento-2", JTextField.class);
        nacimiento.setText("01/06/2026");
        salirDe(nacimiento);
        JComboBox<?> acompanante = en("acompanante-2", JComboBox.class);
        assertEquals("1. Usted (ana)", acompanante.getItemAt(0));
        acompanante.setSelectedIndex(-1);

        en("continuar", JButton.class).doClick();

        assertEquals(Claves.PASAJEROS, actual().clave());
        assertEquals("Pasajero 2: Cada infante debe viajar con un adulto distinto", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertEquals("Cada infante debe viajar con un adulto distinto", en("errorAcompanante-2", JLabel.class).getText());
        assertEquals(0, servidor.veces("registrarPasajeros"));
        assertEquals("Emilia Torres", en("nombres-2", JTextField.class).getText());
        assertEquals("AB12345", en("documento-2", JTextField.class).getText());

        servidor.responder("registrarPasajeros", sinAsientos("registrarPasajeros"));
        servidor.responder("listarAsientosCarrito", RespuestasCarrito.mapa());
        acompanante.setSelectedIndex(0);
        en("continuar", JButton.class).doClick();

        assertEquals(1, servidor.veces("registrarPasajeros"));
        String sobre = servidor.sobre("registrarPasajeros");
        assertTrue(sobre.contains("AB12345") && sobre.contains("PASAPORTE"), sobre);
        assertTrue(sobre.contains("<acompanante>1</acompanante>"), sobre);
        assertEquals(Claves.ASIENTOS, actual().clave());
        assertEquals("Pasajeros registrados", actual().getMensaje());
        assertNull(app.getCarrito().getBorrador());
    }

    @Test
    void unaFechaIlegibleSeMarcaAlSalirYNoSeEnvia() {
        abrirPasajeros(new ConteoPasajeros(1, 0, 0));
        JTextField nacimiento = en("nacimiento-1", JTextField.class);
        nacimiento.setText("31/02/1990");
        salirDe(nacimiento);
        assertEquals("Fecha de nacimiento no válida", en("errorNacimiento-1", JLabel.class).getText());
        en("continuar", JButton.class).doClick();
        assertEquals("Pasajero 1: Fecha de nacimiento no válida", actual().getMensaje());
        assertEquals(0, servidor.veces("registrarPasajeros"));
    }

    @Test
    void elTitularSinFechaRegistradaRecibeLaExplicacionYPuedeEscribirla() {
        abrirPasajeros(new ConteoPasajeros(1, 0, 0));
        JCheckBox titular = en("titular-1", JCheckBox.class);
        titular.doClick();
        assertTrue(en("ayudaTitular-1", JLabel.class).isVisible());
        assertFalse(en("nombres-1", JTextField.class).isVisible());
        assertTrue(en("nacimiento-1", JTextField.class).isVisible());
        servidor.responder("registrarPasajeros", TransporteFalso.error("registrarPasajeros",
                "Fecha de nacimiento no válida"));

        en("continuar", JButton.class).doClick();

        assertEquals(1, servidor.veces("registrarPasajeros"));
        assertTrue(servidor.sobre("registrarPasajeros").contains("<esTitular>true</esTitular>"));
        assertEquals(Claves.PASAJEROS, actual().clave());
        assertEquals("Pasajero 1: Fecha de nacimiento no válida", actual().getMensaje());
        String explicacion = en("errorNacimiento-1", JLabel.class).getText();
        assertTrue(explicacion.contains("no tiene fecha de nacimiento registrada"), explicacion);
        assertTrue(titular.isSelected());
        assertNotNull(app.getCarrito().getBorrador());
    }

    @Test
    void atrasConservaElCarritoYElBorradorDeLosPasajeros() {
        abrirPasajeros(new ConteoPasajeros(1, 1, 0));
        en("nombres-2", JTextField.class).setText("Mateo Torres");
        en("atras", JButton.class).doClick();
        assertEquals(Claves.BUSCAR, actual().clave());
        assertNotNull(app.getCarrito().getCarrito());
        assertEquals(2, app.getCarrito().getBorrador().size());
        panel.mostrar(Claves.PASAJEROS);
        assertEquals("Mateo Torres", en("nombres-2", JTextField.class).getText());
    }

    // ------------------------------------------------------------------ Asientos (S5)

    @Test
    void elMapaDibujaPasilloFilasSalidaAlaZonaPreferenteYOcupadosDeshabilitados() {
        abrirAsientos();
        JPanel mapa = en("mapaAsientos", JPanel.class);
        GridBagLayout grilla = (GridBagLayout) mapa.getLayout();
        assertEquals(4, grilla.getConstraints(asiento("7C")).gridx);
        assertEquals(5, grilla.getConstraints(en("fila-7", JLabel.class)).gridx);
        assertEquals(7, grilla.getConstraints(asiento("1E")).gridx);
        assertNotNull(en("nariz", JComponent.class));
        assertEquals("SALIDA", en("salida-12", JLabel.class).getText());
        assertEquals("≡", en("alaIzquierda-10", JLabel.class).getText());
        assertNull(Componentes.buscarOpcional(mapa, "alaIzquierda-9", JLabel.class));
        assertEquals("+30 %", en("recargo-1", JLabel.class).getText());
        assertNotNull(en("finPreferente", JLabel.class));

        assertFalse(asiento("1E").isEnabled());
        assertEquals("×", asiento("1E").getText());
        assertFalse(asiento("7C").isEnabled());
        assertEquals("R", asiento("7C").getText());
        assertTrue(asiento("7A").isEnabled());
        assertTrue(asiento("1A").getToolTipText().contains("preferente"));
        assertTrue(Componentes.textos(en("leyenda", JPanel.class)).contains("Retenido por otro cliente"));
        assertTrue(en("vuelo", JLabel.class).getText().startsWith("CO103"));
        assertFalse(en("extender", JButton.class).isVisible());
    }

    @Test
    void unAsientoOcupadoEscritoSeRechazaSinLlamarAlServidor() {
        abrirAsientos();
        en("codigoAsiento", JTextField.class).setText("1e");
        en("elegirAsiento", JButton.class).doClick();
        assertEquals("Asiento ocupado: 1E", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertEquals(0, servidor.veces("asignarAsientos"));
    }

    @Test
    void unNinoNoPuedeIrEnLaSalidaDeEmergencia() {
        abrirAsientos();
        en("pasajero-2", JToggleButton.class).doClick();
        asiento("12A").doClick();
        assertEquals("Un niño o un adulto con infante no puede ir en la salida de emergencia", actual().getMensaje());
        assertEquals("", asiento("12A").getText());
        assertEquals(0, servidor.veces("asignarAsientos"));
    }

    @Test
    void losAsientosSeEnvianCuandoTodosTienenUnoYEmpiezaLaCuentaRegresiva() {
        abrirAsientos();
        servidor.responder("asignarAsientos", RespuestasCarrito.asignado("asignarAsientos"));
        asiento("7B").doClick();
        assertEquals("1", asiento("7B").getText());
        assertEquals(0, servidor.veces("asignarAsientos"));
        assertEquals("", panel.getTextoReserva());

        asiento("7A").doClick();

        assertEquals(1, servidor.veces("asignarAsientos"));
        String sobre = servidor.sobre("asignarAsientos");
        assertTrue(sobre.contains("7B") && sobre.contains("7A"), sobre);
        assertEquals("Asientos retenidos: 7B, 7A", actual().getMensaje());
        assertEquals("2", asiento("7A").getText());
        assertEquals("Reserva vence en 10:00", panel.getTextoReserva());
        assertFalse(en("extender", JButton.class).isVisible());
    }

    @Test
    void siElServidorRechazaElAsientoLaSeleccionVuelveAtrasConSuMensaje() {
        abrirAsientos();
        servidor.responder("asignarAsientos", TransporteFalso.error("asignarAsientos", "Asiento ocupado: 7A"));
        servidor.responder("listarAsientosCarrito", mapaCon7AOcupado());
        asiento("7B").doClick();
        asiento("7A").doClick();

        assertEquals(1, servidor.veces("asignarAsientos"));
        assertEquals("Asiento ocupado: 7A", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertEquals("", asiento("7B").getText());
        assertFalse(asiento("7A").isEnabled());
        assertEquals(2, servidor.veces("listarAsientosCarrito"));
        assertEquals("", panel.getTextoReserva());
    }

    @Test
    void laSugerenciaSientaAlGrupoYLoRetiene() {
        abrirAsientos();
        servidor.responder("sugerirAsientos", RespuestasCarrito.sugerencia());
        servidor.responder("asignarAsientos", RespuestasCarrito.asignado("asignarAsientos"));
        en("sugerir", JButton.class).doClick();
        assertEquals(1, servidor.veces("sugerirAsientos"));
        assertTrue(servidor.sobre("sugerirAsientos").contains("false"));
        assertEquals(1, servidor.veces("asignarAsientos"));
        assertEquals("1", asiento("7B").getText());
        assertEquals("2", asiento("7A").getText());
        assertEquals("Asientos retenidos: 7B, 7A", actual().getMensaje());
    }

    @Test
    void extenderApareceEnLosUltimosTresMinutosYSoloUnaVez() {
        abrirAsientos();
        String pocoTiempo = RespuestasCarrito.asignado("asignarAsientos")
                .replace("<segundosRestantes>600</segundosRestantes>", "<segundosRestantes>120</segundosRestantes>");
        servidor.responder("asignarAsientos", pocoTiempo);
        servidor.responder("extenderRetencion", RespuestasCarrito.asignado("extenderRetencion")
                .replace("<extendido>false</extendido>", "<extendido>true</extendido>"));
        asiento("7B").doClick();
        asiento("7A").doClick();
        assertEquals("Reserva vence en 02:00", panel.getTextoReserva());
        JButton extender = en("extender", JButton.class);
        assertTrue(extender.isVisible());

        extender.doClick();

        assertEquals(1, servidor.veces("extenderRetencion"));
        assertEquals("Se extendió su reserva 10 minutos", actual().getMensaje());
        assertFalse(extender.isVisible());
        assertEquals("Reserva vence en 10:00", panel.getTextoReserva());
    }

    @Test
    void continuarAlPagoExigeLosAsientosRetenidos() {
        abrirAsientos();
        en("continuar", JButton.class).doClick();
        assertEquals(Claves.ASIENTOS, actual().clave());
        assertEquals("Asigne un asiento a cada pasajero", actual().getMensaje());
    }

    // ------------------------------------------------------------------ Pago y factura (S6)

    @Test
    void pagoMuestraElDesglosePorPasajeroYVueloConIvaYTotal() {
        abrirPago();
        JTable detalle = en("detalle", JTable.class);
        assertEquals(2, detalle.getRowCount());
        assertEquals("Mateo Torres", detalle.getValueAt(1, 0));
        assertEquals("CO103 UIO→GYE", detalle.getValueAt(1, 1));
        assertEquals("7A", detalle.getValueAt(1, 3));
        assertEquals("−$44,50", detalle.getValueAt(1, 5));
        assertEquals("$133,50", detalle.getValueAt(1, 7));
        assertEquals("$311,50", en("subtotal", JLabel.class).getText());
        assertEquals("IVA 15 %", en("etiquetaIva", JLabel.class).getText());
        assertEquals("$46,73", en("iva", JLabel.class).getText());
        assertEquals("$358,23", en("total", JLabel.class).getText());
        assertEquals("Pagar $358,23", en("pagar", JButton.class).getText());
    }

    @Test
    void elCreditoMuestraLaTablaDeAmortizacionYPagaConConfirmacionEIdempotencia() {
        abrirPago();
        servidor.responder("simularAmortizacion", RespuestasCarrito.amortizacion());
        servidor.responder("pagarCarrito", RespuestasCarrito.pagado());
        en("plazo", JSpinner.class).setValue(3);
        assertEquals(0, servidor.veces("simularAmortizacion"));
        en("credito", JRadioButton.class).doClick();

        assertEquals(1, servidor.veces("simularAmortizacion"));
        JTable cuotas = en("cuotas", JTable.class);
        assertEquals(3, cuotas.getRowCount());
        assertEquals("122,71", cuotas.getValueAt(0, 2));
        assertEquals("0,00", cuotas.getValueAt(2, 5));
        String resumen = en("resumenCredito", JLabel.class).getText();
        assertTrue(resumen.startsWith("3 cuotas de $122,71 · Tasa anual 16,5 %"), resumen);

        en("pagar", JButton.class).doClick();

        assertTrue(dialogos.mostrados().contains("Confirmar pago: Se financiarán $358,23 a crédito en 3 cuotas de "
                + "$122,71.\n\n¿Confirmar pago?"), dialogos.mostrados().toString());
        String sobre = servidor.sobre("pagarCarrito");
        assertTrue(sobre.contains("CREDITO") && sobre.contains("clave-prueba") && sobre.contains("USD"), sobre);
        assertEquals(Claves.INICIO, actual().clave());
        assertEquals("Compra confirmada · Código de reserva FASJMR", actual().getMensaje());
        assertNull(app.getCarrito().getCarrito());

        JPanel factura = ((PagoPantalla) panel.pantalla(Claves.PAGO)).getUltimaFactura();
        assertNotNull(factura);
        assertEquals("FASJMR", Componentes.buscar(factura, "pnr", JLabel.class).getText());
        String textos = Componentes.textos(factura);
        assertTrue(textos.contains("¡Compra confirmada! Buen viaje."), textos);
        assertTrue(textos.contains("Forma de pago: A crédito en 3 cuotas · Cuota $122,71"), textos);
        assertEquals(3, Componentes.buscar(factura, "cuotasFactura", JTable.class).getRowCount());
        assertEquals(2, Componentes.buscar(factura, "detalleFactura", JTable.class).getRowCount());
        assertNotNull(Componentes.buscar(factura, "pase-2", JPanel.class));
        assertTrue(textos.contains("Embarque: 16:30"), textos);
        assertTrue(textos.contains("Asiento: 7B   Clase: ECONÓMICA   Puerta: —   Grupo: 2"), textos);
        assertTrue(Componentes.buscar(factura, "qr-1", JLabel.class).getText().contains("VIAJECITOS|BOLETO|"));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void losImportesDelPagoNoUsanLetraMonoespaciada() {
        abrirPago();
        for (String nombre : List.of("subtotal", "iva", "total")) {
            Font letra = en(nombre, JLabel.class).getFont();
            assertFalse(Font.MONOSPACED.equals(letra.getName()) || Font.MONOSPACED.equals(letra.getFamily()),
                    "«" + nombre + "» usa letra monoespaciada");
        }
        assertEquals("$358,23", en("total", JLabel.class).getText());
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void elPaseDeLaFacturaMuestraElCodigoQrCopiableYSeGuardaComoPng(@TempDir Path carpeta) throws IOException {
        abrirPago();
        servidor.responder("pagarCarrito", RespuestasCarrito.pagado());
        en("pagar", JButton.class).doClick();
        JPanel factura = ((PagoPantalla) panel.pantalla(Claves.PAGO)).getUltimaFactura();
        assertNotNull(factura);

        JTextArea codigo = Componentes.buscar(factura, "codigoQr-1", JTextArea.class);
        assertEquals("VIAJECITOS|BOLETO|00c90c98-40ce-4cae-a75c-782049dc557b", codigo.getText(),
                "el texto del QR es el codigoQr del boleto");
        assertFalse(codigo.isEditable(), "el código se copia pero no se edita");
        assertEquals("VIAJECITOS|BOLETO|310f0878-5d83-407e-9338-8aa3083dd3b6",
                Componentes.buscar(factura, "codigoQr-2", JTextArea.class).getText());

        JPanel pase = Componentes.buscar(factura, "pase-1", JPanel.class);
        JButton guardar = Componentes.buscar(pase, "guardarPase-1", JButton.class);
        assertEquals("Guardar pase como imagen", guardar.getText());
        assertNotNull(Componentes.buscar(factura, "guardarPase-2", JButton.class));
        guardar.doClick();
        assertEquals(0, carpeta.toFile().list().length, "sin pantalla no se abre el diálogo ni se guarda nada");

        File destino = carpeta.resolve("pase.png").toFile();
        Pases.guardarImagen(pase, destino);
        BufferedImage imagen = ImageIO.read(destino);
        assertNotNull(imagen, "el archivo guardado es un PNG legible");
        assertTrue(imagen.getWidth() > 0 && imagen.getHeight() > 0);
        assertTrue(guardar.isVisible(), "el botón vuelve a mostrarse después de guardar");
    }

    @Test
    void sinConfirmarNoSePaga() {
        abrirPago();
        dialogos.confirmar(false);
        en("pagar", JButton.class).doClick();
        assertEquals("Confirmar pago: Se cobrarán $358,23 al contado.\n\n¿Confirmar pago?", dialogos.ultimo());
        assertEquals(0, servidor.veces("pagarCarrito"));
        assertEquals(Claves.PAGO, actual().clave());
        assertNotNull(app.getCarrito().getCarrito());
    }

    @Test
    void laMonedaDeReferenciaMuestraElEquivalenteYViajaEnElPago() {
        abrirPago();
        servidor.responder("convertirMonto", TransporteFalso.ok("convertirMonto", "<importe>358.23</importe>"
                + "<monedaOrigen>USD</monedaOrigen><monedaDestino>EUR</monedaDestino><tasa>0.93365</tasa>"
                + "<convertido>334.46</convertido>"));
        servidor.responder("pagarCarrito", RespuestasCarrito.pagado());
        en("moneda", JComboBox.class).setSelectedItem("EUR");
        assertEquals(1, servidor.veces("convertirMonto"));
        assertEquals("Equivale a 334,46 EUR · Tasa 0,93365 por USD", en("equivalente", JLabel.class).getText());
        en("pagar", JButton.class).doClick();
        String sobre = servidor.sobre("pagarCarrito");
        assertTrue(sobre.contains("EUR") && sobre.contains("CONTADO"), sobre);
    }

    @Test
    void laFacturaMuestraElQrYElInfanteEnBrazosDeSuAdulto() throws IOException {
        abrirPago();
        BufferedImage imagen = new BufferedImage(21, 21, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(imagen, "png", png);
        String infante = "<boletos><idBoleto>1173</idBoleto><pasajero>Emilia Torres</pasajero>"
                + "<numeroVuelo>CO103</numeroVuelo><ciudadOrigen>UIO</ciudadOrigen><ciudadDestino>GYE</ciudadDestino>"
                + "<horaSalida>2026-12-20T17:00</horaSalida><estado>EMITIDO</estado>"
                + "<codigoReserva>FASJMR</codigoReserva><tipoPasajero>INFANTE</tipoPasajero>"
                + "<esInfante>true</esInfante><acompanante>Ana Torres</acompanante>"
                + "<codigoQr>VIAJECITOS|BOLETO|emilia</codigoQr><idVuelo>3</idVuelo>"
                + "<horaLlegada>2026-12-20T17:55</horaLlegada><grupoAbordaje>2</grupoAbordaje>"
                + "<qrPng>" + Base64.getEncoder().encodeToString(png.toByteArray()) + "</qrPng></boletos>";
        servidor.responder("pagarCarrito", RespuestasCarrito.pagado().replace("</factura>", infante + "</factura>"));

        en("pagar", JButton.class).doClick();

        JPanel factura = ((PagoPantalla) panel.pantalla(Claves.PAGO)).getUltimaFactura();
        assertNotNull(factura);
        JPanel pase = Componentes.buscar(factura, "pase-3", JPanel.class);
        String textos = Componentes.textos(pase);
        assertTrue(textos.contains("Pase 3 de 3"), textos);
        assertTrue(textos.contains("Asiento: En brazos"), textos);
        assertEquals("En brazos · Ana Torres", Componentes.buscar(pase, "enBrazos-3", JLabel.class).getText());
        assertNotNull(Componentes.buscar(pase, "qr-3", JLabel.class).getIcon());
    }

    @Test
    void pagoSinAsientosCompletosVuelveAAsientosConElMensaje() {
        abrirCarrito(sinAsientos("crearCarrito"), new ConteoPasajeros(1, 1, 0));
        servidor.responder("consultarCarrito", sinAsientos("consultarCarrito"));
        servidor.responder("listarAsientosCarrito", RespuestasCarrito.mapa());
        panel.mostrar(Claves.PAGO);
        assertEquals(Claves.ASIENTOS, actual().clave());
        assertEquals("Asigne un asiento a cada pasajero", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
    }

    @Test
    void retomarDesdeInicioAbreElPagoConLaReservaLista() {
        abrirCarrito(RespuestasCarrito.asignado("crearCarrito"), new ConteoPasajeros(1, 1, 0));
        panel.mostrar(Claves.INICIO);
        en("retomar", JButton.class).doClick();
        assertEquals(Claves.PAGO, actual().clave());
        assertEquals("$358,23", en("total", JLabel.class).getText());
    }

    @Test
    void lasPantallasDeLaCompraBloqueanSusControlesMientrasProcesan() {
        EjecutorManual ejecutor = new EjecutorManual();
        panel = new PanelPrincipal(app, dialogos, ejecutor);
        abrirAsientos();
        servidor.responder("sugerirAsientos", RespuestasCarrito.sugerencia());
        servidor.responder("asignarAsientos", RespuestasCarrito.asignado("asignarAsientos"));
        ejecutor.retener();
        en("sugerir", JButton.class).doClick();
        assertTrue(actual().isProcesando());
        assertFalse(en("sugerirPreferente", AbstractButton.class).isEnabled());
        assertFalse(asiento("7A").isEnabled());
        assertTrue(panel.isOcupado());
        ejecutor.liberar();
        assertFalse(actual().isProcesando());
        assertTrue(en("sugerirPreferente", AbstractButton.class).isEnabled());
        assertEquals("Asientos retenidos: 7B, 7A", actual().getMensaje());
    }
}
