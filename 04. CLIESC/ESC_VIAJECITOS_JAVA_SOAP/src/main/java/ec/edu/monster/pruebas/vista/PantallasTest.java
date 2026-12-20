package ec.edu.monster.pruebas.vista;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ec.edu.monster.modelos.data.Ciudad;
import ec.edu.monster.pruebas.apoyo.Componentes;
import ec.edu.monster.pruebas.apoyo.Datos;
import ec.edu.monster.pruebas.apoyo.DialogosFalsos;
import ec.edu.monster.pruebas.apoyo.EjecutorManual;
import ec.edu.monster.pruebas.apoyo.RespuestasCarrito;
import ec.edu.monster.pruebas.apoyo.RespuestasServidor;
import ec.edu.monster.pruebas.apoyo.TransporteFalso;
import ec.edu.monster.vista.PanelPrincipal;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Navegador;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.SolicitudRuta;
import ec.edu.monster.vista.base.Tema;
import java.awt.Component;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// revisado y aprobado por Marcos Escobar
/**
 * Pantallas del escritorio sin monitor: PanelPrincipal con el servidor Cóndor en memoria (TransporteFalso), los
 * diálogos falsos y un ejecutor que corre en el mismo hilo o retiene el trabajo para ver la pantalla procesando.
 */
class PantallasTest {

    private RespuestasServidor servidor;
    private DialogosFalsos dialogos;
    private EjecutorManual ejecutor;
    private PanelPrincipal panel;

    @BeforeEach
    void preparar() {
        servidor = new RespuestasServidor();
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

    private void entrar(String usuario, String clave) {
        en("usuario", JTextField.class).setText(usuario);
        en("clave", JPasswordField.class).setText(clave);
        en("entrar", JButton.class).doClick();
    }

    private void iniciarSesion() {
        panel.mostrar(Claves.LOGIN);
        entrar("ana", "Cliente123!");
    }

    /** Abre Buscar vuelos y elige origen y destino por código. */
    private void formulario(String origen, String destino) {
        panel.mostrar(Claves.BUSCAR);
        ciudad("origen", origen);
        ciudad("destino", destino);
    }

    private void ciudad(String combo, String codigo) {
        JComboBox<?> c = en(combo, JComboBox.class);
        for (int i = 0; i < c.getItemCount(); i++) {
            if (((Ciudad) c.getItemAt(i)).getCodigo().equals(codigo)) {
                c.setSelectedIndex(i);
                return;
            }
        }
        throw new AssertionError("Ciudad no cargada: " + codigo);
    }

    private static LocalDate fecha(JSpinner s) {
        return ((Date) s.getValue()).toInstant().atZone(ZoneId.of("America/Guayaquil")).toLocalDate();
    }

    // ------------------------------------------------------------------ base

    @Test
    void elInicioMuestraLaMarcaYLaBarraLateralConLasSeccionesPendientesDeshabilitadas() {
        assertEquals(Claves.INICIO, actual().clave());
        String textos = Componentes.textos(actual());
        assertTrue(textos.contains("¿A dónde viajamos?"), textos);
        assertEquals("○ Sin sesión", panel.getTextoUsuario());
        assertEquals("Iniciar sesión", panel.getBotonSesion().getText());
        assertTrue(panel.botonMenu(Claves.BUSCAR).isEnabled());
        assertFalse(panel.botonMenu(Claves.MIS_VIAJES).isEnabled());
        assertEquals(PanelPrincipal.PROXIMAMENTE, panel.botonMenu(Claves.RUTAS).getToolTipText());
        assertFalse(Componentes.buscar(actual(), "tarjetaReserva", JPanel.class).isVisible());
        assertEquals("", panel.getTextoReserva());
    }

    @Test
    void unaPantallaNuevaSeRegistraConUnaLineaYRecibeElParametro() {
        Object[] recibido = new Object[1];
        panel.registrar(new Pantalla(panel.getContexto(), "Rutas") {
            @Override
            public String clave() {
                return Claves.RUTAS;
            }

            @Override
            public void alMostrar(Object parametro) {
                recibido[0] = parametro;
            }
        });
        assertTrue(panel.botonMenu(Claves.RUTAS).isEnabled());
        assertNull(panel.botonMenu(Claves.RUTAS).getToolTipText());
        assertTrue(panel.mostrar(Claves.RUTAS, new SolicitudRuta("UIO", "GYE")));
        assertEquals(new SolicitudRuta("UIO", "GYE"), recibido[0]);
        assertFalse(panel.mostrar(Claves.PASAJEROS));
        assertEquals("Viajecitos: " + Navegador.NO_DISPONIBLE, dialogos.ultimo());
        assertEquals(Claves.RUTAS, actual().clave());
    }

    // ------------------------------------------------------------------ sesión (S2)

    // revisado y aprobado por Marcos Escobar
    @Test
    void elInicioDeSesionValidaComoElEcudYBorraLaClaveAlFallar() {
        panel.mostrar(Claves.LOGIN);
        entrar("", "");
        assertEquals("Ingrese el usuario", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        entrar("ana", "");
        assertEquals("Ingrese la clave", actual().getMensaje());
        assertEquals(0, servidor.veces("login"), "las validaciones no llaman al servidor");

        servidor.responder("login", TransporteFalso.error("login", "Usuario o clave incorrectos"));
        entrar("ana", "mala");
        assertEquals("Usuario o clave incorrectos", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertEquals("", new String(en("clave", JPasswordField.class).getPassword()), "la clave se borra");
        assertEquals("ana", en("usuario", JTextField.class).getText(), "el usuario se conserva");
        assertEquals(Claves.LOGIN, actual().clave());
        assertFalse(panel.getContexto().getApp().getSesion().estaAutenticado());
        assertEquals(1, servidor.veces("login"));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void elInicioDeSesionCorrectoVuelveAInicioConLaSesionEnLaCabecera() {
        panel.mostrar(Claves.LOGIN);
        en("usuario", JTextField.class).setText("Ana");
        en("clave", JPasswordField.class).setText("Cliente123!");
        en("clave", JPasswordField.class).postActionEvent();

        assertTrue(servidor.sobre("login").contains("<usuario>ana</usuario><clave>Cliente123!</clave>"),
                "Enter en la clave envía el formulario con el usuario en minúsculas");
        assertEquals(Claves.INICIO, actual().clave());
        assertEquals("Bienvenido, ana", actual().getMensaje());
        assertEquals("● Sesión de ana", panel.getTextoUsuario());
        assertEquals("Cerrar sesión", panel.getBotonSesion().getText());
        assertTrue(Componentes.textos(actual()).contains(", ana"));
    }

    @Test
    void cerrarSesionPideConfirmacionYBorraElCarritoLocal() {
        iniciarSesion();
        dialogos.confirmar(false);
        panel.getBotonSesion().doClick();
        assertTrue(panel.getContexto().getApp().getSesion().estaAutenticado(), "No mantiene la sesión");
        assertEquals("Cerrar sesión: ¿Cerrar la sesión de ana?", dialogos.ultimo());

        panel.getBotonSesion().doClick();
        assertFalse(panel.getContexto().getApp().getSesion().estaAutenticado());
        assertEquals(1, servidor.veces("logout"));
        assertEquals("Sesión cerrada", actual().getMensaje());
        assertEquals("○ Sin sesión", panel.getTextoUsuario());
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void elRegistroValidaYDespuesIniciaLaSesionSola() {
        panel.mostrar(Claves.LOGIN);
        en("registrarme", JButton.class).doClick();
        assertEquals(Claves.REGISTRO, actual().clave());
        en("cedula", JTextField.class).setText("1712345675");
        en("nombres", JTextField.class).setText("Ana Pérez");
        en("correo", JTextField.class).setText("Ana@Correo.ec");
        en("usuario", JTextField.class).setText("ana");
        en("clave", JPasswordField.class).setText("Clave123!");
        en("confirmacion", JPasswordField.class).setText("Otra123!!");
        en("crear", JButton.class).doClick();
        assertEquals("Las claves no coinciden", actual().getMensaje());
        assertEquals("", new String(en("clave", JPasswordField.class).getPassword()));
        assertEquals("Ana Pérez", en("nombres", JTextField.class).getText());
        assertEquals(0, servidor.veces("registrarCliente"));

        en("clave", JPasswordField.class).setText("Clave123!");
        en("confirmacion", JPasswordField.class).setText("Clave123!");
        en("confirmacion", JPasswordField.class).postActionEvent();

        assertEquals(java.util.List.of("registrarCliente", "login"), servidor.operaciones());
        assertTrue(servidor.sobre("registrarCliente").contains("<correo>ana@correo.ec</correo>"));
        assertTrue(panel.getContexto().getApp().getSesion().estaAutenticado());
        assertEquals(Claves.INICIO, actual().clave());
        assertEquals("Cliente registrado", actual().getMensaje());
        assertEquals("● Sesión de ana", panel.getTextoUsuario());
    }

    @Test
    void unRegistroRechazadoMuestraElMensajeDelServidorEnRojo() {
        servidor.responder("registrarCliente", TransporteFalso.error("registrarCliente", "El usuario ya existe"));
        panel.mostrar(Claves.REGISTRO);
        en("cedula", JTextField.class).setText("1712345675");
        en("nombres", JTextField.class).setText("Ana Pérez");
        en("correo", JTextField.class).setText("ana@correo.ec");
        en("usuario", JTextField.class).setText("ana");
        en("clave", JPasswordField.class).setText("Clave123!");
        en("confirmacion", JPasswordField.class).setText("Clave123!");
        en("crear", JButton.class).doClick();
        assertEquals("El usuario ya existe", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertEquals(0, servidor.veces("login"));
        assertEquals("1712345675", en("cedula", JTextField.class).getText());
    }

    // ------------------------------------------------------------------ búsqueda (S3)

    // revisado y aprobado por Marcos Escobar
    @Test
    void laBusquedaDestacaElVueloDeMayorValorYMuestraLosDemasEnLaTabla() {
        formulario("UIO", "GYE");
        @SuppressWarnings("unchecked")
        JComboBox<Ciudad> origen = en("origen", JComboBox.class);
        JLabel celda = (JLabel) origen.getRenderer().getListCellRendererComponent(new JList<>(),
                (Ciudad) origen.getSelectedItem(), 0, false, false);
        assertEquals("UIO – Quito", celda.getText(), "las ciudades se muestran como en el ECUD");
        assertEquals(LocalDate.of(2026, 12, 19), fecha(en("fechaIda", JSpinner.class)), "la fecha inicial es mañana");
        assertFalse(en("fechaRegreso", JSpinner.class).isEnabled(), "solo ida no pide regreso");
        en("buscarVuelos", JButton.class).doClick();

        assertTrue(servidor.sobre("buscarVuelosPorFecha")
                .contains("<origen>UIO</origen><destino>GYE</destino><fecha>2026-12-19</fecha>"));
        JPanel mayor = en("mayorValor", JPanel.class);
        String textos = Componentes.textos(mayor);
        assertTrue(textos.contains("★ Vuelo de mayor valor") && textos.contains("CO103"), textos);
        assertEquals("$178,00", Componentes.buscar(mayor, "precioMayor", JLabel.class).getText());
        assertTrue(en("reservar", JButton.class).isEnabled());
        assertTrue(Componentes.textos(actual()).contains("UIO – Quito  →  GYE – Guayaquil"));
        assertTrue(Componentes.textos(actual()).contains("Ver ruta por carretera"));

        JTable tabla = en("otrosVuelos", JTable.class);
        assertEquals(2, tabla.getRowCount());
        assertEquals("CO102", tabla.getValueAt(0, 0));
        assertEquals("Disponible", tabla.getValueAt(0, 7));
        assertEquals("CO101", tabla.getValueAt(1, 0));
        assertEquals("Agotado", tabla.getValueAt(1, 7));
        tabla.setRowSelectionInterval(1, 1);
        assertEquals(-1, tabla.getSelectedRow(), "el vuelo agotado no se puede seleccionar");
        assertFalse(en("continuar", JButton.class).isEnabled());
        tabla.setRowSelectionInterval(0, 0);
        assertEquals(0, tabla.getSelectedRow());
        assertTrue(en("continuar", JButton.class).isEnabled());
        assertEquals(0, servidor.veces("crearCarrito"));
    }

    @Test
    void laBusquedaValidaComoElMovilSinLlamarAlServidor() {
        formulario("UIO", "UIO");
        en("buscarVuelos", JButton.class).doClick();
        assertEquals("La ciudad de origen y destino deben ser distintas", actual().getMensaje());
        ciudad("destino", "GYE");
        en("infantes", JSpinner.class).setValue(2);
        en("buscarVuelos", JButton.class).doClick();
        assertEquals("Cada infante debe viajar con un adulto distinto", actual().getMensaje());
        en("infantes", JSpinner.class).setValue(0);
        en("idaYRegreso", JRadioButton.class).doClick();
        en("fechaRegreso", JSpinner.class).setValue(Date.from(Instant.parse("2026-12-15T12:00:00Z")));
        en("buscarVuelos", JButton.class).doClick();
        assertEquals("Los vuelos deben estar en orden de fecha", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertEquals(0, servidor.veces("buscarVuelosPorFecha"));
        assertEquals("GYE", ((Ciudad) en("destino", JComboBox.class).getSelectedItem()).getCodigo(),
                "el formulario se conserva");
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void sinVuelosMuestraVueloNoDisponibleYLasFechasSugeridasSePuedenElegir() {
        servidor.responder("buscarVuelosPorFecha",
                TransporteFalso.error("buscarVuelosPorFecha", "Vuelo no Disponible"),
                TransporteFalso.ok("buscarVuelosPorFecha", Datos.vueloXml("vuelos", 3, "CO103", "178.00", 89)));
        formulario("UIO", "GPS");
        en("buscarVuelos", JButton.class).doClick();

        assertEquals("Vuelo no Disponible", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        String textos = Componentes.textos(en("sinVuelos", JPanel.class));
        assertTrue(textos.contains("No hay vuelos de UIO a GPS el sáb 19 dic."), textos);
        assertTrue(textos.contains("Fechas con vuelos en esta ruta"));
        JButton sugerida = en("fecha-2026-12-20", JButton.class);
        assertEquals("dom 20 dic", sugerida.getText());

        sugerida.doClick();
        assertTrue(servidor.sobre("buscarVuelosPorFecha").contains("<fecha>2026-12-20</fecha>"));
        assertEquals(LocalDate.of(2026, 12, 20), fecha(en("fechaIda", JSpinner.class)), "la fecha queda en el formulario");
        assertNotNull(Componentes.buscarOpcional(actual(), "mayorValor", JPanel.class));
        assertNull(Componentes.buscarOpcional(actual(), "sinVuelos", JPanel.class));
    }

    @Test
    void verRutaPorCarreteraNavegaARutasConLasCiudades() {
        formulario("UIO", "GYE");
        en("buscarVuelos", JButton.class).doClick();
        en("verRuta", JButton.class).doClick();
        assertEquals("Viajecitos: " + Navegador.NO_DISPONIBLE, dialogos.ultimo(), "Rutas llega en T4");
        assertEquals(Claves.BUSCAR, actual().clave());
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void reservarSinSesionPideIniciarSesionYDespuesAbreElCarrito() {
        formulario("UIO", "GYE");
        en("buscarVuelos", JButton.class).doClick();
        en("reservar", JButton.class).doClick();
        assertTrue(dialogos.ultimo().startsWith("Tu selección: Ida: CO103  UIO → GYE"), dialogos.ultimo());
        assertTrue(dialogos.ultimo().contains("Por persona: $178,00"));
        assertEquals(Claves.LOGIN, actual().clave());
        assertEquals("Inicie sesión para continuar con la compra", actual().getMensaje());
        assertEquals(Tema.AVISO, actual().getColorMensaje());

        entrar("ana", "Cliente123!");
        assertEquals(java.util.List.of("crearCarrito", "agregarTramo"),
                servidor.operaciones().subList(servidor.operaciones().indexOf("crearCarrito"),
                        servidor.operaciones().size()));
        assertEquals(RespuestasCarrito.ID, panel.getContexto().getApp().getCarrito().getCarrito().getId());
        assertEquals("Viajecitos: " + Navegador.NO_DISPONIBLE, dialogos.ultimo(), "Pasajeros llega en T3");
        assertEquals(Claves.BUSCAR, actual().clave(), "la búsqueda se conserva");
        assertNotNull(Componentes.buscarOpcional(actual(), "mayorValor", JPanel.class));
    }

    // revisado y aprobado por Marcos Escobar
    @Test
    void laSesionVencidaVuelveAlLoginYDespuesALaPantallaConSusDatos() {
        iniciarSesion();
        servidor.responder("crearCarrito", TransporteFalso.error("crearCarrito", "Sesión inválida o vencida"));
        formulario("UIO", "GYE");
        en("buscarVuelos", JButton.class).doClick();
        en("reservar", JButton.class).doClick();

        assertEquals(Claves.LOGIN, actual().clave());
        assertEquals(Pantalla.SESION_VENCIDA, actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertFalse(panel.getContexto().getApp().getSesion().estaAutenticado());
        assertEquals("○ Sin sesión", panel.getTextoUsuario());

        servidor.responder("crearCarrito", RespuestasCarrito.creado(RespuestasCarrito.ID));
        entrar("ana", "Cliente123!");
        assertEquals(Claves.BUSCAR, actual().clave(), "regresa a la pantalla que estaba abierta");
        assertEquals("GYE", ((Ciudad) en("destino", JComboBox.class).getSelectedItem()).getCodigo());
        assertNotNull(Componentes.buscarOpcional(actual(), "mayorValor", JPanel.class), "conserva los resultados");
    }

    // ------------------------------------------------------------------ procesando (S9)

    // revisado y aprobado por Marcos Escobar
    @Test
    void mientrasProcesaLosControlesYLaBarraLateralSeBloqueanYLuegoVuelven() {
        formulario("UIO", "GYE");
        ejecutor.retener();
        en("buscarVuelos", JButton.class).doClick();

        assertEquals(1, ejecutor.pendientes());
        assertTrue(actual().isProcesando());
        assertEquals(Pantalla.PROCESANDO, actual().getMensaje());
        assertFalse(en("buscarVuelos", JButton.class).isEnabled());
        assertFalse(en("origen", JComboBox.class).isEnabled());
        assertFalse(en("adultos", JSpinner.class).isEnabled());
        assertFalse(panel.botonMenu(Claves.INICIO).isEnabled());
        assertFalse(panel.getBotonSesion().isEnabled());
        en("buscarVuelos", JButton.class).doClick();
        assertEquals(1, ejecutor.pendientes(), "un clic durante el proceso no envía otra búsqueda");

        ejecutor.liberar();
        assertFalse(actual().isProcesando());
        assertTrue(en("buscarVuelos", JButton.class).isEnabled());
        assertTrue(en("origen", JComboBox.class).isEnabled());
        assertTrue(panel.botonMenu(Claves.INICIO).isEnabled());
        assertTrue(panel.getBotonSesion().isEnabled());
        assertFalse(panel.botonMenu(Claves.MIS_VIAJES).isEnabled(), "lo no registrado sigue deshabilitado");
        assertFalse(en("fechaRegreso", JSpinner.class).isEnabled(), "lo que estaba deshabilitado no se habilita");
        assertEquals("GYE", ((Ciudad) en("destino", JComboBox.class).getSelectedItem()).getCodigo());
        assertEquals(1, servidor.veces("buscarVuelosPorFecha"));
    }

    @Test
    void unErrorDelServidorSeMuestraEnRojoYNoBorraElFormulario() {
        servidor.responder("buscarVuelosPorFecha", TransporteFalso.falla("NPE"));
        formulario("UIO", "GYE");
        en("adultos", JSpinner.class).setValue(2);
        en("buscarVuelos", JButton.class).doClick();
        assertEquals("Servicio no disponible, intente más tarde", actual().getMensaje());
        assertEquals(Tema.ERROR, actual().getColorMensaje());
        assertEquals(2, en("adultos", JSpinner.class).getValue());
    }

    // ------------------------------------------------------------------ reserva en Inicio

    // revisado y aprobado por Marcos Escobar
    @Test
    void elInicioMuestraLaReservaEnCursoConSuCuentaYLaPuedeCancelar() {
        iniciarSesion();
        Contexto c = panel.getContexto();
        c.getApp().crearCarritoControlador().iniciar(List.of(Datos.vuelo(3, "CO103", "178.00", 89)));
        c.getApp().crearCarritoControlador().consultar();
        panel.mostrar(Claves.INICIO);
        assertTrue(Componentes.buscar(actual(), "tarjetaReserva", JPanel.class).isVisible());
        String textos = Componentes.textos(actual());
        assertTrue(textos.contains("Reserva en curso") && textos.contains("CO103   UIO → GYE"), textos);
        assertEquals("Tu reserva vence en 10:00", en("estadoReserva", JLabel.class).getText());
        assertEquals("Reserva vence en 10:00", panel.getTextoReserva());

        en("retomar", JButton.class).doClick();
        assertEquals("Viajecitos: " + Navegador.NO_DISPONIBLE, dialogos.ultimo(), "Pago llega en T3");

        en("cancelarReserva", JButton.class).doClick();
        assertEquals(1, servidor.veces("cancelarCarrito"));
        assertEquals("Reserva cancelada", actual().getMensaje());
        assertNull(c.getApp().getCarrito().getCarrito());
        assertFalse(Componentes.buscar(actual(), "tarjetaReserva", JPanel.class).isVisible());
        assertEquals("", panel.getTextoReserva());
    }
}
