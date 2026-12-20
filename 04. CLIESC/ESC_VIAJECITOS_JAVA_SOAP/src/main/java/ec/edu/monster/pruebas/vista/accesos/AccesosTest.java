package ec.edu.monster.pruebas.vista.accesos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.modelos.data.Resultado;
import ec.edu.monster.pruebas.apoyo.Componentes;
import ec.edu.monster.pruebas.apoyo.DialogosFalsos;
import ec.edu.monster.pruebas.apoyo.EjecutorManual;
import ec.edu.monster.pruebas.apoyo.RespuestasCarrito;
import ec.edu.monster.pruebas.apoyo.RespuestasServidor;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import ec.edu.monster.vista.PanelPrincipal;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.Pases;
import ec.edu.monster.vista.base.SolicitudRuta;
import ec.edu.monster.vista.base.Tema;
import java.awt.Component;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Base64;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

// revisado y aprobado por Marcos Escobar
/**
 * Mis viajes, Verificar boleto, Rutas, Oficinas y Convertir moneda sin monitor: PanelPrincipal con el servidor
 * Cóndor en memoria (TransporteFalso), OSRM reemplazado por un proveedor fijo y los diálogos falsos.
 */
class AccesosTest {

    private static final String BOLETO_INFANTE = "<boleto><idBoleto>77</idBoleto><pasajero>LUCAS PÉREZ</pasajero>"
            + "<numeroVuelo>CO106</numeroVuelo><ciudadOrigen>UIO</ciudadOrigen><ciudadDestino>CUE</ciudadDestino>"
            + "<horaSalida>2026-12-20T08:30</horaSalida><estado>EMITIDO</estado>"
            + "<codigoReserva>K7M2QX</codigoReserva><tipoPasajero>INFANTE</tipoPasajero>"
            + "<esInfante>true</esInfante><acompanante>ANA PÉREZ</acompanante>"
            + "<codigoQr>VIAJECITOS|BOLETO|x</codigoQr><clase>ECONOMICA</clase><grupoAbordaje>2</grupoAbordaje></boleto>";

    private RespuestasServidor servidor;
    private DialogosFalsos dialogos;
    private EjecutorManual ejecutor;
    private PanelPrincipal panel;

    @BeforeEach
    void preparar() {
        servidor = new RespuestasServidor();
        servidor.responder("listarMisCompras", RespuestasCarrito.misCompras());
        servidor.responder("listarOficinasActivas", TransporteFalso.ok("listarOficinasActivas",
                oficina(1, "Matriz Quito", "Av. Amazonas N24", "UIO", "OFICINA", "-0.2000", "-78.4900")
                        + oficina(2, "Aeropuerto Mariscal Sucre", "Tababela", "UIO", "AEROPUERTO", "-0.1292", "-78.3575")
                        + oficina(3, "Centro Guayaquil", "Av. 9 de Octubre", "GYE", "OFICINA", "-2.1900", "-79.8800")));
        servidor.responder("listarMonedas", TransporteFalso.ok("listarMonedas",
                "<monedas>USD</monedas><monedas>EUR</monedas><monedas>JPY</monedas>"));
        servidor.responder("convertirMonto", TransporteFalso.ok("convertirMonto", "<monedaOrigen>USD</monedaOrigen>"
                + "<monedaDestino>EUR</monedaDestino><importe>100.00</importe><tasa>0.93365</tasa>"
                + "<convertido>93.37</convertido>"));
        dialogos = new DialogosFalsos();
        ejecutor = new EjecutorManual();
        panel = new PanelPrincipal(servidor.app(), dialogos, ejecutor);
    }

    @AfterEach
    void cerrar() {
        servidor.cerrar();
    }

    private Pantalla actual() {
        return panel.getPantallaActual();
    }

    private <T extends Component> T en(String nombre, Class<T> tipo) {
        return Componentes.buscar(actual(), nombre, tipo);
    }

    private void entrar() {
        en("usuario", JTextField.class).setText("ana");
        en("clave", JPasswordField.class).setText("Cliente123!");
        en("entrar", JButton.class).doClick();
    }

    private void elegirCiudad(String combo, String codigo) {
        JComboBox<?> c = en(combo, JComboBox.class);
        for (int i = 0; i < c.getItemCount(); i++) {
            if (((Ciudad) c.getItemAt(i)).getCodigo().equals(codigo)) {
                c.setSelectedIndex(i);
                return;
            }
        }
        throw new AssertionError("Ciudad no cargada: " + codigo);
    }

    private static String oficina(int id, String nombre, String direccion, String ciudad, String tipo, String lat,
                                  String lon) {
        return "<oficinas><idOficina>" + id + "</idOficina><nombre>" + nombre + "</nombre><direccion>" + direccion
                + "</direccion><ciudad>" + ciudad + "</ciudad><tipo>" + tipo + "</tipo><horario>08:00 a 18:00</horario>"
                + "<telefono>022944900</telefono><estado>ACTIVA</estado><latitud>" + lat + "</latitud><longitud>"
                + lon + "</longitud></oficinas>";
    }

    private static String qrPng() throws IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(21, 21, BufferedImage.TYPE_INT_RGB), "png", salida);
        return Base64.getEncoder().encodeToString(salida.toByteArray());
    }

    // ------------------------------------------------------------------ barra lateral

    @Test
    void lasCincoSeccionesDeAccesosQuedanHabilitadasEnLaBarraLateral() {
        for (String clave : new String[] {Claves.MIS_VIAJES, Claves.VERIFICAR, Claves.RUTAS, Claves.OFICINAS,
            Claves.CONVERSION}) {
            assertTrue(panel.registrada(clave), clave);
            assertTrue(panel.botonMenu(clave).isEnabled(), clave);
            assertNull(panel.botonMenu(clave).getToolTipText(), clave);
        }
    }

    // ------------------------------------------------------------------ Mis viajes (S7)

    // revisado y aprobado por Marcos Escobar
    @Test
    void misViajesExigeSesionYAgrupaLasComprasPorPnrEnProximosYPasados() {
        assertFalse(panel.mostrar(Claves.MIS_VIAJES));
        assertEquals(Claves.LOGIN, actual().clave());
        assertEquals("Inicie sesión para ver sus viajes", actual().getMensaje());
        assertEquals(Tema.AVISO, actual().getColorMensaje());
        assertEquals(0, servidor.veces("listarMisCompras"));

        entrar();
        assertEquals(Claves.MIS_VIAJES, actual().clave());
        assertEquals(1, servidor.veces("listarMisCompras"));
        assertTrue(servidor.sobre("listarMisCompras").contains("<token>tok-ana</token>"));
        String textos = Componentes.textos(actual());
        assertTrue(textos.contains("Próximos") && textos.contains("Pasados"), textos);
        JTable proximos = en("proximos", JTable.class);
        assertEquals(2, proximos.getRowCount());
        assertEquals("KXPLMN", proximos.getValueAt(0, 0), "el más cercano primero");
        assertEquals("FASJMR", proximos.getValueAt(1, 0));
        assertEquals("UIO → GYE", proximos.getValueAt(1, 2));
        assertEquals("20/12/2026 17:00", proximos.getValueAt(1, 3));
        assertEquals("$358,23", proximos.getValueAt(1, 4));
        assertEquals("Crédito 3 m", proximos.getValueAt(1, 5));
        JTable pasados = en("pasados", JTable.class);
        assertEquals(1, pasados.getRowCount());
        assertEquals("QWERTY", pasados.getValueAt(0, 0));
        assertEquals("Contado", pasados.getValueAt(0, 5));
        assertFalse(en("verFactura-proximos", JButton.class).isEnabled(), "sin fila elegida no abre factura");
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void abrirUnaCompraMuestraSuFacturaConPnrLineasTotalesYPasesConQr() throws IOException {
        String factura = RespuestasCarrito.pagado().replace("pagarCarrito", "consultarFactura")
                .replaceFirst("<codigoQr>", "<qrPng>" + qrPng() + "</qrPng><codigoQr>");
        servidor.responder("consultarFactura", factura);
        panel.mostrar(Claves.LOGIN);
        entrar();
        panel.mostrar(Claves.MIS_VIAJES);
        JTable proximos = en("proximos", JTable.class);
        proximos.setRowSelectionInterval(1, 1);
        en("verFactura-proximos", JButton.class).doClick();

        assertEquals(1, servidor.veces("consultarFactura"));
        assertTrue(servidor.sobre("consultarFactura").contains(">1147<"), servidor.sobre("consultarFactura"));
        assertEquals("FASJMR", en("pnr", JLabel.class).getText());
        assertEquals("Total: $358,23", en("totalFactura", JLabel.class).getText());
        JTable detalle = en("detalleFactura", JTable.class);
        assertEquals(2, detalle.getRowCount());
        assertEquals("Mateo Torres", detalle.getValueAt(1, 0));
        assertEquals("7A", detalle.getValueAt(1, 4));
        assertEquals("ECONÓMICA", detalle.getValueAt(1, 5));
        assertEquals("$133,50", detalle.getValueAt(1, 9));
        String textos = Componentes.textos(en("factura", JPanel.class));
        assertTrue(textos.contains("3 cuotas de $122,71"), textos);
        assertTrue(textos.contains("Pase 1 de 2") && textos.contains("Pase 2 de 2"), textos);
        assertTrue(textos.contains("Embarque: 16:30"), textos);

        JLabel conImagen = Componentes.buscar(en("pase-1171", JPanel.class), "qr", JLabel.class);
        assertNotNull(conImagen.getIcon(), "el QR del servidor se muestra como imagen");
        JLabel sinImagen = Componentes.buscar(en("pase-1172", JPanel.class), "qr", JLabel.class);
        assertNull(sinImagen.getIcon());
        assertTrue(sinImagen.getText().contains("VIAJECITOS|BOLETO|310f0878-5d83-407e-9338-8aa3083dd3b6"));

        en("volverViajes", JButton.class).doClick();
        assertEquals(2, servidor.veces("listarMisCompras"), "volver consulta otra vez la lista");
        assertNotNull(Componentes.buscarOpcional(actual(), "proximos", JTable.class));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void elPaseDeMisViajesMuestraElCodigoQrCopiableYSeGuardaComoPng(@TempDir Path carpeta) throws IOException {
        String factura = RespuestasCarrito.pagado().replace("pagarCarrito", "consultarFactura")
                .replaceFirst("<codigoQr>", "<qrPng>" + qrPng() + "</qrPng><codigoQr>");
        servidor.responder("consultarFactura", factura);
        panel.mostrar(Claves.LOGIN);
        entrar();
        panel.mostrar(Claves.MIS_VIAJES);
        en("proximos", JTable.class).setRowSelectionInterval(1, 1);
        en("verFactura-proximos", JButton.class).doClick();

        JPanel pase = en("pase-1171", JPanel.class);
        JTextArea codigo = Componentes.buscar(pase, "codigoQr", JTextArea.class);
        assertEquals("VIAJECITOS|BOLETO|00c90c98-40ce-4cae-a75c-782049dc557b", codigo.getText(),
                "el texto del QR es el codigoQr del boleto");
        assertFalse(codigo.isEditable(), "el código se copia pero no se edita");
        assertEquals("VIAJECITOS|BOLETO|310f0878-5d83-407e-9338-8aa3083dd3b6",
                Componentes.buscar(en("pase-1172", JPanel.class), "codigoQr", JTextArea.class).getText(),
                "cada pase muestra el código de su boleto");

        JButton guardar = Componentes.buscar(pase, "guardarPase", JButton.class);
        assertEquals("Guardar pase como imagen", guardar.getText());
        assertTrue(guardar.isEnabled());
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
    void sinComprasMisViajesMuestraElEstadoVacio() {
        servidor.responder("listarMisCompras", TransporteFalso.ok("listarMisCompras", ""));
        panel.mostrar(Claves.LOGIN);
        entrar();
        panel.mostrar(Claves.MIS_VIAJES);
        String textos = Componentes.textos(en("sinCompras", JPanel.class));
        assertTrue(textos.contains("Aún no tiene compras"), textos);
        assertNull(Componentes.buscarOpcional(actual(), "proximos", JTable.class));
    }

    // ------------------------------------------------------------------ Verificar boleto (S7)

    // revisado y aprobado por Marcos Escobar
    @Test
    void verificarUnBoletoValidoSinSesionMuestraVueloAsientoClaseGrupoYPnr() {
        servidor.responder("consultarBoleto", TransporteFalso.ok("consultarBoleto", BOLETO_INFANTE));
        panel.mostrar(Claves.VERIFICAR);
        assertEquals(Claves.VERIFICAR, actual().clave(), "no exige sesión");
        assertEquals("Ingrese el código QR del boleto",
                en("codigoQr", JTextField.class).getClientProperty("JTextField.placeholderText"));
        en("codigoQr", JTextField.class).setText("  VIAJECITOS|BOLETO|x\n");
        en("codigoQr", JTextField.class).postActionEvent();

        assertTrue(servidor.sobre("consultarBoleto").contains("<codigoQr>VIAJECITOS|BOLETO|x</codigoQr>"));
        assertEquals("Boleto válido", actual().getMensaje());
        assertEquals(Tema.EXITO, actual().getColorMensaje());
        assertEquals("Vuelo: CO106", en("vueloBoleto", JLabel.class).getText());
        assertEquals("Asiento: En brazos", en("asientoBoleto", JLabel.class).getText());
        assertEquals("Clase: ECONÓMICA", en("claseBoleto", JLabel.class).getText());
        assertEquals("Grupo: 2", en("grupoBoleto", JLabel.class).getText());
        assertEquals("Reserva: K7M2QX", en("pnrBoleto", JLabel.class).getText());
        assertEquals("En brazos · ANA PÉREZ", en("enBrazos", JLabel.class).getText());
        assertFalse(panel.getContexto().getApp().getSesion().estaAutenticado());
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void verificarUnCodigoVacioOInexistenteMuestraElErrorEnRojoYConservaElCodigo() {
        panel.mostrar(Claves.VERIFICAR);
        en("verificar", JButton.class).doClick();
        assertEquals("Ingrese el código QR del boleto", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertEquals(0, servidor.veces("consultarBoleto"));

        servidor.responder("consultarBoleto", TransporteFalso.error("consultarBoleto", "Boleto no registrado"));
        en("codigoQr", JTextField.class).setText("VIAJECITOS|BOLETO|nada");
        en("verificar", JButton.class).doClick();
        assertEquals("Boleto no registrado", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertNull(Componentes.buscarOpcional(actual(), "tarjetaBoleto", JPanel.class));
        assertEquals("VIAJECITOS|BOLETO|nada", en("codigoQr", JTextField.class).getText());
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void mientrasVerificaLosControlesSeBloqueanYLuegoVuelven() {
        servidor.responder("consultarBoleto", TransporteFalso.ok("consultarBoleto", BOLETO_INFANTE));
        panel.mostrar(Claves.VERIFICAR);
        en("codigoQr", JTextField.class).setText("VIAJECITOS|BOLETO|x");
        ejecutor.retener();
        en("verificar", JButton.class).doClick();
        assertTrue(actual().isProcesando());
        assertEquals(Pantalla.PROCESANDO, actual().getMensaje());
        assertFalse(en("verificar", JButton.class).isEnabled());
        assertFalse(en("codigoQr", JTextField.class).isEnabled());
        assertFalse(panel.botonMenu(Claves.RUTAS).isEnabled());
        en("verificar", JButton.class).doClick();
        assertEquals(1, ejecutor.pendientes());

        ejecutor.liberar();
        assertTrue(en("verificar", JButton.class).isEnabled());
        assertTrue(en("codigoQr", JTextField.class).isEnabled());
        assertTrue(panel.botonMenu(Claves.RUTAS).isEnabled());
        assertEquals(1, servidor.veces("consultarBoleto"));
    }

    // ------------------------------------------------------------------ Rutas (S7)

    // revisado y aprobado por Marcos Escobar
    @Test
    void rutasRechazaLaMismaCiudadSinConsultarNiElCatalogoNiOsrm() {
        panel.mostrar(Claves.RUTAS);
        @SuppressWarnings("unchecked")
        JComboBox<Ciudad> origen = en("origen", JComboBox.class);
        JLabel celda = (JLabel) origen.getRenderer().getListCellRendererComponent(new javax.swing.JList<>(),
                (Ciudad) origen.getSelectedItem(), 0, false, false);
        assertEquals("UIO – Quito", celda.getText());
        en("calcular", JButton.class).doClick();
        assertEquals("Seleccione dos ciudades distintas", actual().getMensaje(), "sin destino");
        elegirCiudad("destino", "UIO");
        en("calcular", JButton.class).doClick();
        assertEquals("Seleccione dos ciudades distintas", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertEquals(0, servidor.veces("listarCatalogoVuelos"));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void rutasConUnaSolicitudCalculaYMarcaLaMasCortaYLaMasRapidaFrenteAlVuelo() {
        panel.mostrar(Claves.RUTAS, new SolicitudRuta("UIO", "GYE"));
        assertEquals("GYE", ((Ciudad) en("destino", JComboBox.class).getSelectedItem()).getCodigo());
        assertEquals(1, servidor.veces("listarCatalogoVuelos"));
        JTable rutas = en("rutas", JTable.class);
        assertEquals(2, rutas.getRowCount());
        assertEquals("Ruta 1", rutas.getValueAt(0, 0));
        assertEquals("436 km", rutas.getValueAt(0, 1));
        assertEquals("8 h 30 min", rutas.getValueAt(0, 2));
        assertEquals("Más rápida", rutas.getValueAt(0, 3));
        assertEquals("421 km", rutas.getValueAt(1, 1));
        assertEquals("Más corta", rutas.getValueAt(1, 3));
        assertEquals("✈ En avión: 55 min", en("duracionVuelo", JLabel.class).getText());
        assertEquals("▬ Por carretera: 9 h 10 min · 421 km", en("duracionCarretera", JLabel.class).getText());
        assertEquals("El avión ahorra 8 h 15 min", en("ahorro", JLabel.class).getText());
        assertEquals("", actual().getMensaje());
    }

    @Test
    void verRutaPorCarreteraDesdeLaBusquedaAbreRutasConLasCiudades() {
        panel.mostrar(Claves.BUSCAR);
        elegirCiudad("origen", "UIO");
        elegirCiudad("destino", "GYE");
        en("buscarVuelos", JButton.class).doClick();
        en("verRuta", JButton.class).doClick();
        assertEquals(Claves.RUTAS, actual().clave());
        assertEquals(2, en("rutas", JTable.class).getRowCount());
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void siOsrmFallaRutasMuestraNoSePudoCalcularLaRutaConLaDuracionDelVuelo() {
        servidor.cerrar();
        servidor = new RespuestasServidor().rutas((a, b, c, d) -> Resultado.error("sin red"));
        panel = new PanelPrincipal(servidor.app(), dialogos, ejecutor);
        panel.mostrar(Claves.RUTAS, new SolicitudRuta("UIO", "GYE"));
        assertEquals("No se pudo calcular la ruta", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertNull(Componentes.buscarOpcional(actual(), "rutas", JTable.class));
        assertEquals("✈ En avión: 55 min", en("duracionVuelo", JLabel.class).getText());
    }

    // ------------------------------------------------------------------ Oficinas (S8)

    // revisado y aprobado por Marcos Escobar
    @Test
    void oficinasSeOrdenanPorNombreYConCoordenadasPorDistancia() {
        panel.mostrar(Claves.OFICINAS);
        JTable tabla = en("oficinas", JTable.class);
        assertEquals("Ordenadas por nombre", en("orden", JLabel.class).getText());
        assertEquals(3, tabla.getRowCount());
        assertEquals("Aeropuerto Mariscal Sucre", tabla.getValueAt(0, 0));
        assertEquals("Aeropuerto", tabla.getValueAt(0, 1));
        assertEquals("Centro Guayaquil", tabla.getValueAt(1, 0));
        assertEquals("Matriz Quito", tabla.getValueAt(2, 0));
        assertEquals("", tabla.getValueAt(0, 6));

        en("latitud", JTextField.class).setText("abc");
        en("longitud", JTextField.class).setText("-79.9");
        en("ordenar", JButton.class).doClick();
        assertEquals("Ingrese coordenadas válidas", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertEquals("Aeropuerto Mariscal Sucre", tabla.getValueAt(0, 0), "la lista no cambia");

        en("latitud", JTextField.class).setText("-2,17");
        en("longitud", JTextField.class).postActionEvent();
        assertEquals("Ordenadas por distancia", en("orden", JLabel.class).getText());
        assertEquals("Centro Guayaquil", tabla.getValueAt(0, 0));
        assertEquals("Matriz Quito", tabla.getValueAt(1, 0));
        assertEquals("Aeropuerto Mariscal Sucre", tabla.getValueAt(2, 0));
        assertEquals("3,1 km", tabla.getValueAt(0, 6));
        assertEquals(1, servidor.veces("listarOficinasActivas"), "ordenar no llama al servidor");
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void comoLlegarCalculaLasRutasHastaLaOficinaElegida() {
        panel.mostrar(Claves.OFICINAS);
        JTable tabla = en("oficinas", JTable.class);
        assertFalse(en("comoLlegar", JButton.class).isEnabled());
        tabla.setRowSelectionInterval(2, 2);
        en("comoLlegar", JButton.class).doClick();
        assertEquals("Ingrese coordenadas válidas", actual().getMensaje(), "sin punto de partida");

        en("latitud", JTextField.class).setText("-0.1807");
        en("longitud", JTextField.class).setText("-78.4678");
        tabla.setRowSelectionInterval(2, 2);
        en("comoLlegar", JButton.class).doClick();
        assertEquals("Cómo llegar a Matriz Quito", en("tituloRuta", JLabel.class).getText());
        JTable rutas = en("rutasOficina", JTable.class);
        assertEquals(2, rutas.getRowCount());
        assertEquals("Más rápida", rutas.getValueAt(0, 3));
        assertEquals("Más corta", rutas.getValueAt(1, 3));
    }

    @Test
    void sinOficinasSeMuestraElMensajeEnRojo() {
        servidor.responder("listarOficinasActivas", TransporteFalso.ok("listarOficinasActivas", ""));
        panel.mostrar(Claves.OFICINAS);
        assertEquals("No hay oficinas disponibles", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertEquals(0, en("oficinas", JTable.class).getRowCount());
    }

    // ------------------------------------------------------------------ Convertir moneda (S8)

    // revisado y aprobado por Marcos Escobar
    @Test
    void convertirExigeSesionYMuestraElResultadoConLaTasa() {
        assertFalse(panel.mostrar(Claves.CONVERSION));
        assertEquals(Claves.LOGIN, actual().clave());
        assertEquals("Inicie sesión para convertir importes", actual().getMensaje());
        entrar();
        assertEquals(Claves.CONVERSION, actual().clave());
        assertEquals("EUR", en("moneda", JComboBox.class).getSelectedItem());
        assertEquals(3, en("moneda", JComboBox.class).getItemCount());

        en("importe", JTextField.class).setText("abc");
        en("convertir", JButton.class).doClick();
        assertEquals("Ingrese un importe válido en USD", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertEquals(0, servidor.veces("convertirMonto"));

        en("importe", JTextField.class).setText("100");
        en("importe", JTextField.class).postActionEvent();
        assertTrue(servidor.sobre("convertirMonto")
                .contains("<token>tok-ana</token><importe>100</importe><monedaDestino>EUR</monedaDestino>"),
                servidor.sobre("convertirMonto"));
        assertEquals("100,00 USD  =  93,37 EUR", en("convertido", JLabel.class).getText());
        assertEquals("1 USD = 0,93365 EUR", en("tasa", JLabel.class).getText());
        assertEquals("100", en("importe", JTextField.class).getText());
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void laSesionVencidaAlConvertirVuelveAlLoginYDespuesAConvertir() {
        panel.mostrar(Claves.LOGIN);
        entrar();
        panel.mostrar(Claves.CONVERSION);
        servidor.responder("convertirMonto", TransporteFalso.error("convertirMonto", "Sesión inválida o vencida"));
        en("importe", JTextField.class).setText("50");
        en("convertir", JButton.class).doClick();
        assertEquals(Claves.LOGIN, actual().clave());
        assertEquals(Pantalla.SESION_VENCIDA, actual().getMensaje());
        assertFalse(panel.getContexto().getApp().getSesion().estaAutenticado());
        entrar();
        assertEquals(Claves.CONVERSION, actual().clave());
        assertEquals("50", en("importe", JTextField.class).getText());
    }
}
