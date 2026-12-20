package ec.edu.monster.vista.pantallas;

import ec.edu.monster.controlador.CarritoControlador;
import ec.edu.monster.controlador.CuentaRegresiva;
import ec.edu.monster.modelos.data.Tramo;
import ec.edu.monster.modelos.data.Vuelo;
import ec.edu.monster.utils.Formato;
import ec.edu.monster.vista.base.Claves;
import ec.edu.monster.vista.base.Contexto;
import ec.edu.monster.vista.base.Pantalla;
import ec.edu.monster.vista.base.Tema;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.time.LocalTime;
import java.time.ZoneId;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

// revisado y aprobado por Marcos Escobar
/**
 * Inicio, como el del móvil: saludo, la marca con los monstruos, el acceso a Buscar vuelos y, si hay sesión y un
 * carrito abierto, la tarjeta «Reserva en curso» con sus vuelos, la cuenta regresiva, «Retomar» y «Cancelar
 * reserva». Retomar consulta el carrito y abre el paso pendiente con Claves.paraRetomar (pantallas de T3).
 */
public class InicioPantalla extends Pantalla {

    private final JLabel saludo = Tema.etiqueta("", Tema.subtitulo(), null);
    private final JPanel tarjeta = new JPanel();
    private final JButton buscar = new JButton("Buscar vuelos");
    private final JButton retomar = new JButton("Retomar");
    private final JButton cancelar = new JButton("Cancelar reserva");

    // revisado y aprobado por Marcos Escobar
    public InicioPantalla(Contexto ctx) {
        super(ctx, "Viajecitos SA");
        buscar.setName("buscar");
        retomar.setName("retomar");
        cancelar.setName("cancelarReserva");
        tarjeta.setName("tarjetaReserva");
        buscar.setMnemonic(KeyEvent.VK_U);
        retomar.setMnemonic(KeyEvent.VK_T);
        cancelar.setMnemonic(KeyEvent.VK_A);
        buscar.addActionListener(e -> navegador().mostrar(Claves.BUSCAR));
        retomar.addActionListener(e -> retomar());
        cancelar.addActionListener(e -> cancelar());

        JPanel columna = new JPanel();
        columna.setLayout(new BoxLayout(columna, BoxLayout.Y_AXIS));
        columna.setOpaque(false);
        saludo.setAlignmentX(LEFT_ALIGNMENT);
        columna.add(saludo);
        columna.add(Box.createVerticalStrut(6));
        JLabel lema = Tema.etiqueta("Vuelos de Aerolíneas Cóndor, desde su escritorio.", getFont(), Tema.SECUNDARIO);
        lema.setAlignmentX(LEFT_ALIGNMENT);
        columna.add(lema);
        columna.add(Box.createVerticalStrut(16));
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        acciones.setOpaque(false);
        acciones.setAlignmentX(LEFT_ALIGNMENT);
        acciones.add(buscar);
        columna.add(acciones);
        columna.add(Box.createVerticalStrut(20));
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        tarjeta.setAlignmentX(LEFT_ALIGNMENT);
        tarjeta.setVisible(false);
        columna.add(tarjeta);

        JPanel contenido = new JPanel(new BorderLayout(24, 0));
        contenido.setOpaque(false);
        contenido.add(columna, BorderLayout.CENTER);
        ImageIcon marca = Tema.imagen("monstruos_bienvenida.png", 260);
        if (marca != null) {
            JLabel imagen = new JLabel(marca);
            imagen.setVerticalAlignment(JLabel.TOP);
            contenido.add(imagen, BorderLayout.EAST);
        }
        setContenido(contenido);
    }

    @Override
    public String clave() {
        return Claves.INICIO;
    }

    @Override
    public JButton botonPorOmision() {
        return buscar;
    }

    // revisado y aprobado por Marcos Escobar
    @Override
    public void alMostrar(Object parametro) {
        refrescar();
    }

    // revisado y aprobado por Marcos Escobar
    /** Saludo según la hora de Ecuador y la tarjeta de la reserva en curso. */
    public void refrescar() {
        boolean sesion = app.getSesion().estaAutenticado();
        int hora = LocalTime.now(app.getReloj().withZone(ZoneId.of("America/Guayaquil"))).getHour();
        String momento = hora < 12 ? "Buenos días" : hora < 19 ? "Buenas tardes" : "Buenas noches";
        saludo.setText(sesion ? momento + ", " + app.getSesion().getSesion().getUsuario() : "¿A dónde viajamos?");

        CarritoControlador carrito = app.crearCarritoControlador();
        tarjeta.removeAll();
        boolean hayReserva = sesion && carrito.actual() != null;
        tarjeta.setVisible(hayReserva);
        if (hayReserva) {
            Tema.tarjeta(tarjeta, Tema.DESTACADO, Tema.BORDE_DESTACADO);
            JLabel titulo = Tema.etiqueta("Reserva en curso", Tema.subtitulo(), null);
            tarjeta.add(titulo);
            for (Tramo tramo : carrito.actual().getTramos()) {
                Vuelo v = tramo.getVuelo();
                tarjeta.add(new JLabel(v.getNumero() + "   " + v.getOrigen() + " → " + v.getDestino() + "   ·   "
                        + Formato.fechaCorta(v.getSalida().toLocalDate()) + " " + Formato.hora(v.getSalida())));
            }
            JLabel estado;
            if (carrito.hayReservaAbierta()) {
                long segundos = carrito.segundosRestantes();
                Color color = CuentaRegresiva.enAviso(segundos) ? Tema.ERROR : Tema.AVISO;
                estado = Tema.etiqueta("Tu reserva vence en " + CuentaRegresiva.texto(segundos), getFont(), color);
            } else {
                estado = Tema.etiqueta("Sin asientos retenidos todavía", getFont(), Tema.SECUNDARIO);
            }
            estado.setName("estadoReserva");
            tarjeta.add(estado);
            tarjeta.add(Box.createVerticalStrut(8));
            JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            botones.setOpaque(false);
            botones.setAlignmentX(LEFT_ALIGNMENT);
            botones.add(retomar);
            botones.add(Box.createHorizontalStrut(10));
            botones.add(cancelar);
            tarjeta.add(botones);
        }
        tarjeta.revalidate();
        tarjeta.repaint();
    }

    // revisado y aprobado por Marcos Escobar
    /** Como «Retomar» del móvil: consulta el carrito y abre Pago si todos tienen asiento, o el paso pendiente. */
    private void retomar() {
        CarritoControlador carrito = app.crearCarritoControlador();
        ejecutar(carrito::consultar, r -> navegador().mostrar(Claves.paraRetomar(r.getDatos())), r -> {
            fallo(r);
            refrescar();
        });
    }

    // revisado y aprobado por Marcos Escobar
    private void cancelar() {
        if (!dialogos().confirmar(this, "Cancelar reserva", "Se liberarán los asientos retenidos. ¿Cancelar la reserva?")) {
            return;
        }
        CarritoControlador carrito = app.crearCarritoControlador();
        ejecutar(carrito::cancelar, r -> {
            refrescar();
            mostrarExito("Reserva cancelada");
        }, r -> {
            fallo(r);
            refrescar();
        });
    }
}
